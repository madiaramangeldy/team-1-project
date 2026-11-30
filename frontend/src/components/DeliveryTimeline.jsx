/**
 * US-14: жеткізу кезеңдері (State паттернінің мәртебелері).
 * Өзі алып кетсе — тек екі кезең: «Дайындалуда» → «Берілді».
 */
const COURIER_STEPS = [['NEW', 'Дайындалуда'], ['ASSIGNED', 'Курьер тағайындалды'], ['PICKED_UP', 'Жолда'], ['DELIVERED', 'Жеткізілді']];
const PICKUP_STEPS = [['NEW', 'Дайындалуда'], ['DELIVERED', 'Берілді']];

export default function DeliveryTimeline({ status, pickup }) {
  const steps = pickup ? PICKUP_STEPS : COURIER_STEPS;
  const current = steps.findIndex(([key]) => key === status);
  return (
    <div className="timeline">
      {steps.map(([key, label], i) => (
        <div key={key} className={`step ${i <= current ? 'done' : ''}`}>{label}</div>
      ))}
    </div>
  );
}
