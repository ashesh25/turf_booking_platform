export type TurfStatus = "pending" | "active" | "rejected";

export interface Turf {
  id: string;
  ownerId: string;
  ownerName: string;
  name: string;
  description: string;
  address: string;
  city: string;
  lat: number | null;
  lng: number | null;
  sports: string[];
  amenities: string[];
  photos: string[];
  pricePerHour: number;
  weekendPricePerHour: number;
  openTime: string;
  closeTime: string;
  slotMinutes: number;
  pricing?: PriceRule[];
  status: TurfStatus;
}

// Overrides the base rate. Empty sport means all sports.
export interface PriceRule {
  sport: string;
  day: "all" | "weekday" | "weekend";
  from: string;
  to: string;
  pricePerHour: number;
}

export const SPORTS = ["Football", "Cricket", "Badminton", "Tennis", "Basketball", "Pickleball"];
export const AMENITIES = ["Floodlights", "Parking", "Washroom", "Drinking water", "Changing room", "Cafe", "First aid"];
