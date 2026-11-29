import { useEffect, useRef, useState, type FormEvent } from "react";
import {
  type User,
  createUserWithEmailAndPassword,
  onAuthStateChanged,
  sendPasswordResetEmail,
  signInWithEmailAndPassword,
  signOut,
  updateProfile,
} from "firebase/auth";
import { doc, getDoc, serverTimestamp, setDoc } from "firebase/firestore";
import { auth, db } from "./firebase";
import Dashboard from "./Dashboard";

type State =
  | { kind: "loading" }
  | { kind: "signedOut" }
  | { kind: "denied"; user: User }
  | { kind: "ready"; user: User; name: string; role: "owner" | "admin" };

async function loadProfile(user: User): Promise<State> {
  try {
    const data = (await getDoc(doc(db, "users", user.uid))).data();
    if (data && (data.role === "owner" || data.role === "admin") && data.status === "active") {
      return { kind: "ready", user, name: data.name ?? user.displayName ?? "", role: data.role };
    }
  } catch {
    // fall through to denied
  }
  return { kind: "denied", user };
}

export default function AuthGate() {
  const [state, setState] = useState<State>({ kind: "loading" });
  const signingUp = useRef(false);

  useEffect(
    () =>
      onAuthStateChanged(auth, async (user) => {
        if (signingUp.current) return;
        if (!user) return setState({ kind: "signedOut" });
        setState({ kind: "loading" });
        setState(await loadProfile(user));
      }),
    [],
  );

  const signUp = async (name: string, phone: string, email: string, password: string) => {
    signingUp.current = true;
    try {
      const cred = await createUserWithEmailAndPassword(auth, email, password);
      await updateProfile(cred.user, { displayName: name });
      await setDoc(doc(db, "users", cred.user.uid), {
        name,
        phone,
        email,
        role: "owner",
        status: "active",
        createdAt: serverTimestamp(),
      });
      setState(await loadProfile(cred.user));
    } finally {
      signingUp.current = false;
    }
  };

  if (state.kind === "loading") return <div className="auth-page"><p>Loading…</p></div>;
  if (state.kind === "ready") {
    return (
      <Dashboard
        uid={state.user.uid}
        name={state.name}
        email={state.user.email ?? ""}
        role={state.role}
        onSignOut={() => signOut(auth)}
      />
    );
  }
  return <AuthForm denied={state.kind === "denied" ? state.user : undefined} onSignUp={signUp} />;
}

function friendlyError(e: unknown) {
  const code = (e as { code?: string }).code ?? "";
  if (code.includes("email-already-in-use")) return "An account with this email already exists. Try signing in.";
  if (code.includes("weak-password")) return "Password must be at least 6 characters.";
  if (code.includes("invalid-email")) return "Enter a valid email address.";
  if (code.includes("invalid-credential") || code.includes("wrong-password") || code.includes("user-not-found")) {
    return "Incorrect email or password.";
  }
  if (code.includes("too-many-requests")) return "Too many attempts. Try again in a few minutes.";
  return "Something went wrong. Please try again.";
}

function AuthForm({
  denied,
  onSignUp,
}: {
  denied?: User;
  onSignUp: (name: string, phone: string, email: string, password: string) => Promise<void>;
}) {
  const [mode, setMode] = useState<"signin" | "signup">("signin");
  const [name, setName] = useState("");
  const [phone, setPhone] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [info, setInfo] = useState("");
  const [busy, setBusy] = useState(false);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setError("");
    setInfo("");
    try {
      if (mode === "signin") await signInWithEmailAndPassword(auth, email.trim(), password);
      else await onSignUp(name.trim(), phone.trim(), email.trim(), password);
    } catch (err) {
      setError(friendlyError(err));
    } finally {
      setBusy(false);
    }
  };

  const reset = async () => {
    if (!email.trim()) return setError("Enter your email first, then tap “Forgot password”.");
    try {
      await sendPasswordResetEmail(auth, email.trim());
      setError("");
      setInfo("Password reset email sent.");
    } catch (err) {
      setError(friendlyError(err));
    }
  };

  const signup = mode === "signup";

  return (
    <div className="auth-page">
      <form className="auth-card" onSubmit={submit}>
        <div className="auth-brand">Game<span>On</span></div>
        <p className="auth-sub">{signup ? "Create your venue owner account" : "Owner & admin console"}</p>
        {denied && (
          <div className="auth-error">
            {denied.email ?? "This account"} doesn’t have owner or admin access (uid: {denied.uid}).
            <button type="button" className="auth-link" onClick={() => signOut(auth)}>Sign out</button>
          </div>
        )}
        {signup && (
          <>
            <label>Full name<input value={name} onChange={(e) => setName(e.target.value)} required autoComplete="name" /></label>
            <label>Mobile number<input type="tel" value={phone} onChange={(e) => setPhone(e.target.value)} required pattern="[0-9+ ]{10,14}" autoComplete="tel" /></label>
          </>
        )}
        <label>Email<input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required autoComplete="email" /></label>
        <label>Password<input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required minLength={6} autoComplete={signup ? "new-password" : "current-password"} /></label>
        {error && <div className="auth-error">{error}</div>}
        {info && <div className="auth-info">{info}</div>}
        <button className="auth-primary" disabled={busy}>{busy ? "Please wait…" : signup ? "Create account" : "Sign in"}</button>
        {!signup && <button type="button" className="auth-link plain" onClick={reset}>Forgot password?</button>}
        <button type="button" className="auth-link plain" onClick={() => { setMode(signup ? "signin" : "signup"); setError(""); setInfo(""); }}>
          {signup ? "Already have an account? Sign in" : "New turf owner? Create an account"}
        </button>
      </form>
    </div>
  );
}
