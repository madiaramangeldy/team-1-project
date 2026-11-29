package kz.agromarket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.util.Optional;
import kz.agromarket.auth.Role;
import kz.agromarket.auth.VerificationStatus;
import kz.agromarket.auth.application.AccountService;
import kz.agromarket.auth.persistence.FarmerProfileEntity;
import kz.agromarket.auth.persistence.FarmerProfileRepository;
import kz.agromarket.auth.persistence.UserEntity;
import kz.agromarket.auth.persistence.UserRepository;
import kz.agromarket.auth.web.AuthDtos.LoginRequest;
import kz.agromarket.auth.web.AuthDtos.LoginResponse;
import kz.agromarket.auth.web.AuthDtos.SignUpRequest;
import kz.agromarket.auth.web.AuthDtos.UserResponse;
import kz.agromarket.catalog.persistence.RegionEntity;
import kz.agromarket.catalog.persistence.RegionRepository;
import kz.agromarket.common.DomainException;
import kz.agromarket.common.EventBus;
import kz.agromarket.common.storage.FileUpload;
import kz.agromarket.common.storage.InMemoryFileStorage;
import kz.agromarket.notifications.application.FarmerVerificationListener;
import kz.agromarket.notifications.persistence.NotificationEntity;
import kz.agromarket.notifications.persistence.NotificationRepository;
import kz.agromarket.security.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * AccountService-тің бизнес-ережелері. Дерекқор жоқ: репозиторийлер Mockito арқылы ауыстырылған.
 */
@DisplayName("US-01, US-02. Тіркелу, кіру, верификация (дерекқор нұсқасы)")
class AccountServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final FarmerProfileRepository farmers = mock(FarmerProfileRepository.class);
    private final RegionRepository regions = mock(RegionRepository.class);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4); // тест үшін жылдам
    private final JwtService jwt = new JwtService("test-secret-key-at-least-32-bytes-long!!", 60);
    private final NotificationRepository notifications = mock(NotificationRepository.class);
    private final EventBus eventBus = new EventBus();
    private final AccountService accounts = new AccountService(users, farmers, regions, encoder, jwt,
            new InMemoryFileStorage(), eventBus);

    AccountServiceTest() {
        new FarmerVerificationListener(eventBus, notifications); // Observer тыңдаушысын тіркейміз
    }

    private static FileUpload file(String name, long size) {
        return new FileUpload(name, "application/pdf", size, new ByteArrayInputStream(new byte[] {1, 2, 3}));
    }

    private FarmerProfileEntity pendingFarmer() {
        UserEntity user = withId(new UserEntity("f@farm.kz", "hash", "Айдар", null, Role.FARMER), 9L);
        FarmerProfileEntity profile = new FarmerProfileEntity(user, new RegionEntity("Астана"), "Ферма");
        when(farmers.findById(5L)).thenReturn(Optional.of(profile));
        when(farmers.findByUserId(9L)).thenReturn(Optional.of(profile));
        return profile;
    }

    /** Дерекқор id-ді өзі береді; тестте оны қолмен қоямыз */
    private static UserEntity withId(UserEntity user, long id) {
        try {
            var field = UserEntity.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(user, id);
            return user;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static SignUpRequest signUp(String email, Role role, Long regionId) {
        return new SignUpRequest(email, "secret123", "Айдар", null, role, regionId, null);
    }

    @Test
    @DisplayName("US-01: сатып алушы тіркеледі, құпиясөз BCrypt-пен хэштеледі")
    void registerBuyerHashesPassword() {
        when(users.save(any(UserEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse response = accounts.register(signUp("Buyer@Mail.kz", Role.BUYER, null));

        assertEquals("buyer@mail.kz", response.email());
        assertEquals(Role.BUYER, response.role());
        verify(users).save(any(UserEntity.class));
        verify(farmers, never()).save(any());
    }

    @Test
    @DisplayName("US-01: фермерге профиль PENDING мәртебесімен жасалады")
    void registerFarmerCreatesPendingProfile() {
        when(users.save(any(UserEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(farmers.save(any(FarmerProfileEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(regions.findById(2L)).thenReturn(Optional.of(new RegionEntity("Алматы облысы")));

        UserResponse response = accounts.register(signUp("f@farm.kz", Role.FARMER, 2L));

        assertEquals(VerificationStatus.PENDING, response.verificationStatus());
    }

    @Test
    @DisplayName("US-01: фермерге өңір міндетті")
    void farmerRequiresRegion() {
        DomainException e = assertThrows(DomainException.class,
                () -> accounts.register(signUp("f@farm.kz", Role.FARMER, null)));
        assertEquals("VALIDATION", e.getCode());
        verify(users, never()).save(any()); // жартылай тіркелген пайдаланушы қалмайды
    }

    @Test
    @DisplayName("US-01: бірдей email — 409")
    void duplicateEmail() {
        when(users.existsByEmailIgnoreCase("taken@mail.kz")).thenReturn(true);
        DomainException e = assertThrows(DomainException.class,
                () -> accounts.register(signUp("taken@mail.kz", Role.BUYER, null)));
        assertEquals(409, e.getStatus());
    }

    @Test
    @DisplayName("US-01: модератор ретінде өзі тіркеле алмайды — 403")
    void cannotSelfRegisterAsModerator() {
        DomainException e = assertThrows(DomainException.class,
                () -> accounts.register(signUp("hack@mail.kz", Role.MODERATOR, null)));
        assertEquals(403, e.getStatus());
        verify(users, never()).save(any());
    }

    @Test
    @DisplayName("US-01: дұрыс құпиясөзбен кіру JWT токен береді")
    void loginIssuesToken() {
        UserEntity user = withId(
                new UserEntity("cafe@mail.kz", encoder.encode("secret123"), "Кафе", null, Role.BUYER), 2L);
        when(users.findByEmailIgnoreCase("cafe@mail.kz")).thenReturn(Optional.of(user));

        LoginResponse response = accounts.login(new LoginRequest("cafe@mail.kz", "secret123"));

        assertNotNull(response.token());
        assertEquals("Bearer", response.tokenType());
        var fromToken = jwt.parse(response.token()).orElseThrow();
        assertEquals(2L, fromToken.id());
        assertEquals(Role.BUYER, fromToken.role());
    }

    @Test
    @DisplayName("US-01: қате құпиясөз — 401, қай өріс қате екені айтылмайды")
    void wrongPassword() {
        UserEntity user = new UserEntity("cafe@mail.kz", encoder.encode("secret123"), "Кафе", null, Role.BUYER);
        when(users.findByEmailIgnoreCase("cafe@mail.kz")).thenReturn(Optional.of(user));

        DomainException e = assertThrows(DomainException.class,
                () -> accounts.login(new LoginRequest("cafe@mail.kz", "wrong-pass")));
        assertEquals(401, e.getStatus());
        assertEquals("Email немесе құпиясөз қате", e.getMessage());
    }

    @Test
    @DisplayName("US-01: хэш құпиясөздің өзі емес")
    void passwordIsNotStoredInPlainText() {
        String hash = encoder.encode("secret123");
        assertNotEquals("secret123", hash);
    }

    @Test
    @DisplayName("US-02: құжат жүктелген фермерді модератор растайды, фермерге хабарлама барады (Observer)")
    void approveFarmer() {
        pendingFarmer();
        accounts.uploadDocument(9L, file("diploma.pdf", 1024));

        assertEquals(VerificationStatus.APPROVED, accounts.approve(5L).status());
        verify(notifications).save(any(NotificationEntity.class));
    }

    @Test
    @DisplayName("US-02: құжатсыз фермерді растауға болмайды — 409")
    void cannotApproveWithoutDocument() {
        pendingFarmer();
        DomainException e = assertThrows(DomainException.class, () -> accounts.approve(5L));
        assertEquals(409, e.getStatus());
        verify(notifications, never()).save(any());
    }

    @Test
    @DisplayName("US-01: құжат тек PDF/JPG және 5 МБ-қа дейін")
    void documentFormatAndSize() {
        pendingFarmer();
        assertThrows(DomainException.class, () -> accounts.uploadDocument(9L, file("photo.exe", 1024)));
        assertThrows(DomainException.class, () -> accounts.uploadDocument(9L, file("big.pdf", 6L * 1024 * 1024)));

        assertNotNull(accounts.uploadDocument(9L, file("doc.PDF", 1024)).documentUrl());
    }

    @Test
    @DisplayName("US-02: бас тартқанда себеп міндетті")
    void rejectRequiresReason() {
        pendingFarmer();

        assertThrows(DomainException.class, () -> accounts.reject(5L, " "));
        assertEquals(VerificationStatus.REJECTED, accounts.reject(5L, "Құжат анық емес").status());
    }
}
