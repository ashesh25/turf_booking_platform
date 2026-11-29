export function isValidBookingWindow(startAt, endAt) {
  return Number.isFinite(startAt) && Number.isFinite(endAt) && endAt > startAt;
}