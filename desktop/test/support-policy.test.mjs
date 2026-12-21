import assert from "node:assert/strict";
import test from "node:test";
import { DONATION_URL, donationUrl, supportIsDue, supportMonth } from "../src/utils/support.js";

test("monthly support uses calendar months, survives year changes and ignores clock rollback", () => {
    const december = new Date(2026, 11, 31, 23, 59);
    const january = new Date(2027, 0, 1, 0, 1);
    assert.equal(supportMonth(december), "2026-12");
    assert.equal(supportIsDue(null, december), true);
    assert.equal(supportIsDue("2026-12", december), false);
    assert.equal(supportIsDue("2026-12", january), true);
    assert.equal(supportIsDue("2027-01", december), false);
    assert.equal(supportIsDue("2026-13", december), true);
    assert.throws(() => supportMonth(new Date("invalid")), RangeError);
});

test("support links keep the existing recipient, prefill EUR and leave custom amounts empty", () => {
    assert.equal(donationUrl(), DONATION_URL);
    assert.equal(donationUrl(null), DONATION_URL);
    for (const amount of [5, 10, 25, 50]) {
        const url = new URL(donationUrl(amount));
        assert.equal(url.origin, "https://www.paypal.com");
        assert.equal(url.pathname, `/paypalme/lorenzodemarco92/${amount}EUR`);
        assert.equal(url.search, "");
    }
    for (const amount of [0, -5, 7, NaN, Infinity, 10.01])
        assert.throws(() => donationUrl(amount), RangeError);
});
