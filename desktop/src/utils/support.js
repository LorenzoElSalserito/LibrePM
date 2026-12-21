export const DONATION_URL = "https://www.paypal.com/paypalme/lorenzodemarco92";

export const DONATION_TIERS = [
  { amount: 5, effect: "support.effect5" },
  { amount: 10, effect: "support.effect10", suggested: true },
  { amount: 25, effect: "support.effect25" },
  { amount: 50, effect: "support.effect50" },
];

/** @param {number | null} amount */
export function donationUrl(amount = null) {
  if (amount === null) return DONATION_URL;
  if (!DONATION_TIERS.some((tier) => tier.amount === amount))
    throw new RangeError("Unsupported donation tier");
  return `${DONATION_URL}/${amount}EUR`;
}

/** Calendar month in the device's local timezone. */
export function supportMonth(date = new Date()) {
  if (!Number.isFinite(date.getTime())) throw new RangeError("Invalid support date");
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}`;
}

/** @param {unknown} previousMonth */
export function supportIsDue(previousMonth, date = new Date()) {
  const current = supportMonth(date);
  if (typeof previousMonth !== "string" || !/^\d{4}-(0[1-9]|1[0-2])$/.test(previousMonth))
    return true;
  // A clock rollback must not repeat a month already acknowledged.
  return previousMonth < current;
}

/** @param {string} userId */
export function supportStorageKey(userId) {
  return `librepm_support_last_month:${userId}`;
}
