import { useRef, useState, type FormEvent } from "react";
import { collection, doc, serverTimestamp, setDoc } from "firebase/firestore";
import { deleteObject, getDownloadURL, ref, uploadBytes } from "firebase/storage";
import { LocateFixed, X } from "lucide-react";
import { db, storage } from "./firebase";
import { AMENITIES, SPORTS, type PriceRule, type Turf } from "./types";

const MAX_PHOTOS = 6;

interface Props {
  ownerId: string;
  ownerName: string;
  existing?: Turf;
  onClose: () => void;
}

function toggle(list: string[], value: string) {
  return list.includes(value) ? list.filter((v) => v !== value) : [...list, value];
}

export default function TurfForm({ ownerId, ownerName, existing, onClose }: Props) {
  const turfId = useRef(existing?.id ?? doc(collection(db, "turfs")).id).current;
  const [name, setName] = useState(existing?.name ?? "");
  const [description, setDescription] = useState(existing?.description ?? "");
  const [address, setAddress] = useState(existing?.address ?? "");
  const [city, setCity] = useState(existing?.city ?? "");
  const [lat, setLat] = useState<number | null>(existing?.lat ?? null);
  const [lng, setLng] = useState<number | null>(existing?.lng ?? null);
  const [sports, setSports] = useState<string[]>(existing?.sports ?? []);
  const [amenities, setAmenities] = useState<string[]>(existing?.amenities ?? []);
  const [price, setPrice] = useState(String(existing?.pricePerHour ?? ""));
  const [weekendPrice, setWeekendPrice] = useState(String(existing?.weekendPricePerHour ?? ""));
  const [openTime, setOpenTime] = useState(existing?.openTime ?? "06:00");
  const [closeTime, setCloseTime] = useState(existing?.closeTime ?? "23:00");
  const [slotMinutes, setSlotMinutes] = useState(existing?.slotMinutes ?? 60);
  const [rules, setRules] = useState<PriceRule[]>(existing?.pricing ?? []);

  const updateRule = (i: number, patch: Partial<PriceRule>) =>
    setRules((rs) => rs.map((r, idx) => (idx === i ? { ...r, ...patch } : r)));
  const [photos, setPhotos] = useState<string[]>(existing?.photos ?? []);
  const [removed, setRemoved] = useState<string[]>([]);
  const [uploading, setUploading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  const locate = () => {
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setLat(pos.coords.latitude);
        setLng(pos.coords.longitude);
      },
      () => setError("Couldn’t get your location. Allow location access and try again."),
    );
  };

  const addPhotos = async (files: FileList | null) => {
    if (!files?.length) return;
    const room = MAX_PHOTOS - photos.length;
    if (room <= 0) return setError(`You can add up to ${MAX_PHOTOS} photos.`);
    setError("");
    setUploading(true);
    try {
      const urls: string[] = [];
      for (const file of Array.from(files).slice(0, room)) {
        if (!file.type.startsWith("image/") || file.size > 5 * 1024 * 1024) {
          throw new Error("Photos must be images under 5 MB.");
        }
        const path = `turfs/${ownerId}/${turfId}/${Date.now()}-${file.name.replace(/[^\w.-]/g, "_")}`;
        const fileRef = ref(storage, path);
        await uploadBytes(fileRef, file, { contentType: file.type });
        urls.push(await getDownloadURL(fileRef));
      }
      setPhotos((p) => [...p, ...urls]);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Photo upload failed.");
    } finally {
      setUploading(false);
    }
  };

  const removePhoto = (url: string) => {
    setPhotos((p) => p.filter((u) => u !== url));
    if (existing?.photos.includes(url)) setRemoved((r) => [...r, url]);
  };

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setError("");
    const pricePerHour = Number(price);
    const weekend = weekendPrice ? Number(weekendPrice) : pricePerHour;
    if (!(pricePerHour > 0)) return setError("Enter a valid price per hour.");
    if (openTime >= closeTime) return setError("Closing time must be after opening time.");
    if (!sports.length) return setError("Select at least one sport.");
    for (const r of rules) {
      if (!(r.pricePerHour > 0)) return setError("Every custom price needs a price above 0.");
      if (r.from >= r.to) return setError("In custom pricing, the end time must be after the start time.");
    }

    setSaving(true);
    try {
      const data = {
        ownerId,
        ownerName,
        name: name.trim(),
        description: description.trim(),
        address: address.trim(),
        city: city.trim(),
        lat,
        lng,
        sports,
        amenities,
        photos,
        pricePerHour,
        weekendPricePerHour: weekend,
        pricing: rules,
        // Security rules check a booking's rate against this flat list.
        priceOptions: [...new Set([pricePerHour, weekend, ...rules.map((r) => r.pricePerHour)])],
        openTime,
        closeTime,
        slotMinutes,
        status: existing?.status ?? "pending",
        updatedAt: serverTimestamp(),
        ...(existing ? {} : { createdAt: serverTimestamp() }),
      };
      await setDoc(doc(db, "turfs", turfId), data, { merge: true });
      await Promise.allSettled(removed.map((url) => deleteObject(ref(storage, url))));
      onClose();
    } catch (e) {
      const code = (e as { code?: string }).code ?? "unknown";
      setError(`Couldn’t save the turf (${code}). Check your connection and permissions.`);
      setSaving(false);
    }
  };

  return (
    <div className="modal-backdrop">
      <form className="modal" onSubmit={submit}>
        <div className="modal-head">
          <h2>{existing ? "Edit turf" : "List a new turf"}</h2>
          <button type="button" className="icon-button" onClick={onClose} aria-label="Close"><X size={20} /></button>
        </div>

        <label>Turf name<input value={name} onChange={(e) => setName(e.target.value)} required maxLength={80} /></label>
        <label>Description<textarea value={description} onChange={(e) => setDescription(e.target.value)} rows={3} maxLength={600} /></label>

        <div className="form-row">
          <label>City<input value={city} onChange={(e) => setCity(e.target.value)} required /></label>
          <label>Address<input value={address} onChange={(e) => setAddress(e.target.value)} required /></label>
        </div>
        <div className="form-row loc-row">
          <button type="button" className="auth-secondary" onClick={locate}><LocateFixed size={15} /> Use my current location</button>
          <span className="muted">{lat !== null && lng !== null ? `${lat.toFixed(5)}, ${lng.toFixed(5)}` : "No pin set (needed for “near me” search)"}</span>
        </div>

        <fieldset><legend>Sports</legend>
          <div className="chips">{SPORTS.map((s) => (
            <label key={s} className={`chip ${sports.includes(s) ? "chip-on" : ""}`}>
              <input type="checkbox" checked={sports.includes(s)} onChange={() => setSports(toggle(sports, s))} />{s}
            </label>))}
          </div>
        </fieldset>
        <fieldset><legend>Amenities</legend>
          <div className="chips">{AMENITIES.map((a) => (
            <label key={a} className={`chip ${amenities.includes(a) ? "chip-on" : ""}`}>
              <input type="checkbox" checked={amenities.includes(a)} onChange={() => setAmenities(toggle(amenities, a))} />{a}
            </label>))}
          </div>
        </fieldset>

        <div className="form-row">
          <label>Price / hour (₹)<input type="number" min="1" value={price} onChange={(e) => setPrice(e.target.value)} required /></label>
          <label>Weekend price / hour (₹)<input type="number" min="1" value={weekendPrice} onChange={(e) => setWeekendPrice(e.target.value)} placeholder="Same as weekday" /></label>
        </div>
        <fieldset><legend>Custom pricing (optional)</legend>
          <p className="muted">Override the base price for a sport or time window, e.g. evening peak hours or cricket only. The most specific match wins.</p>
          {rules.map((r, i) => (
            <div className="rule-row" key={i}>
              <select value={r.sport} onChange={(e) => updateRule(i, { sport: e.target.value })}>
                <option value="">All sports</option>
                {sports.map((s) => <option key={s} value={s}>{s}</option>)}
              </select>
              <select value={r.day} onChange={(e) => updateRule(i, { day: e.target.value as PriceRule["day"] })}>
                <option value="all">Every day</option><option value="weekday">Weekdays</option><option value="weekend">Weekends</option>
              </select>
              <input type="time" value={r.from} onChange={(e) => updateRule(i, { from: e.target.value })} aria-label="From" />
              <input type="time" value={r.to} onChange={(e) => updateRule(i, { to: e.target.value })} aria-label="To" />
              <input type="number" min="1" placeholder="₹ / hr" value={r.pricePerHour || ""} onChange={(e) => updateRule(i, { pricePerHour: Number(e.target.value) })} aria-label="Price per hour" />
              <button type="button" className="icon-button" onClick={() => setRules(rules.filter((_, idx) => idx !== i))} aria-label="Remove rule"><X size={16} /></button>
            </div>
          ))}
          <button type="button" className="auth-secondary" onClick={() => setRules([...rules, { sport: "", day: "all", from: "18:00", to: "22:00", pricePerHour: 0 }])}>+ Add pricing rule</button>
        </fieldset>

        <div className="form-row">
          <label>Opens<input type="time" value={openTime} onChange={(e) => setOpenTime(e.target.value)} required /></label>
          <label>Closes<input type="time" value={closeTime} onChange={(e) => setCloseTime(e.target.value)} required /></label>
          <label>Slot length
            <select value={slotMinutes} onChange={(e) => setSlotMinutes(Number(e.target.value))}>
              <option value={30}>30 min</option><option value={60}>60 min</option><option value={90}>90 min</option>
            </select>
          </label>
        </div>

        <fieldset><legend>Photos (optional, {photos.length}/{MAX_PHOTOS})</legend>
          <div className="photo-grid">
            {photos.map((url) => (
              <div className="photo-tile" key={url}>
                <img src={url} alt="" />
                <button type="button" onClick={() => removePhoto(url)} aria-label="Remove photo"><X size={14} /></button>
              </div>
            ))}
            {photos.length < MAX_PHOTOS && (
              <label className="photo-add">{uploading ? "Uploading…" : "+ Add"}
                <input type="file" accept="image/*" multiple hidden disabled={uploading} onChange={(e) => { addPhotos(e.target.files); e.target.value = ""; }} />
              </label>
            )}
          </div>
        </fieldset>

        {error && <div className="auth-error">{error}</div>}
        {!existing && <p className="muted">New listings are reviewed by an admin before players can see them.</p>}
        <div className="modal-actions">
          <button type="button" className="auth-secondary" onClick={onClose}>Cancel</button>
          <button className="auth-primary" disabled={saving || uploading}>{saving ? "Saving…" : "Save turf"}</button>
        </div>
      </form>
    </div>
  );
}
