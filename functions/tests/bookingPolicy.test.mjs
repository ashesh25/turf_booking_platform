import test from "node:test";
import assert from "node:assert/strict";
import { isValidBookingWindow } from "../src/bookingPolicy.mjs";

test("accepts a positive booking interval", () => {
  assert.equal(isValidBookingWindow(100, 200), true);
});

test("rejects zero-length, reversed, and non-numeric intervals", () => {
  assert.equal(isValidBookingWindow(100, 100), false);
  assert.equal(isValidBookingWindow(200, 100), false);
  assert.equal(isValidBookingWindow(Number.NaN, 200), false);
});