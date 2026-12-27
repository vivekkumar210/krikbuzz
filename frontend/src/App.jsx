import { useEffect, useState } from "react";
import { api } from "./api";
import { useMatchFeed } from "./useMatchFeed";

const MATCH = "demo";

const label = (b) =>
    b.wicketType ? "W" : b.extraType === "WIDE" ? "Wd" : b.extraType === "NO_BALL" ? "Nb" : String(b.runsBat);
const kind = (b) =>
    b.wicketType ? "w" : b.runsBat === 6 ? "six" : b.runsBat === 4 ? "four" : b.extraType ? "ex" : "";

const sr = (r, b) => (b ? ((r * 100) / b).toFixed(2) : "0.00");
const ovs = (legal) => `${Math.floor(legal / 6)}.${legal % 6}`;
const eco = (r, legal) => (legal ? ((r * 6) / legal).toFixed(2) : "0.00");
const NO_BAT = { runs: 0, balls: 0, fours: 0, sixes: 0 };
const NO_BOWL = { legal: 0, runs: 0, wickets: 0, maidens: 0 };

function TopBar({ onLogout }) {
    return (
        <div className="topbar">
            <div className="wrap">
                <span className="logo">krik<b>buzz</b> <em>live</em></span>
                {onLogout && <button className="ghost" onClick={onLogout}>Log out</button>}
            </div>
        </div>
    );
}

function Login({ onDone }) {
    const [mode, setMode] = useState("login");
    const [f, setF] = useState({ name: "", email: "", password: "" });
    const [error, setError] = useState("");

    async function submit(e) {
        e.preventDefault();
        setError("");
        try {
            const body = mode === "login" ? { email: f.email, password: f.password } : f;
            const res = await api("/auth/" + mode, body);
            localStorage.setItem("token", res.token);
            onDone();
        } catch (err) {
            setError(err.message);
        }
    }
    const set = (k) => (e) => setF({ ...f, [k]: e.target.value });

    return (
        <>
            <TopBar />
            <form className="panel login" onSubmit={submit}>
                <h2>{mode === "login" ? "Log in to follow the match" : "Create your account"}</h2>
                {mode === "signup" && <label>Name<input value={f.name} onChange={set("name")} required /></label>}
                <label>Email<input type="email" value={f.email} onChange={set("email")} required /></label>
                <label>Password<input type="password" minLength={6} value={f.password} onChange={set("password")} required /></label>
                {error && <p role="alert" className="error">{error}</p>}
                <button className="primary">{mode === "login" ? "Log in" : "Sign up"}</button>
                <button type="button" className="textbtn" onClick={() => setMode(mode === "login" ? "signup" : "login")}>
                    {mode === "login" ? "New here? Sign up" : "Have an account? Log in"}
                </button>
            </form>
        </>
    );
}

function Batting({ latest, card }) {
    const overDone = !latest.extraType && latest.legalBalls % 6 === 0;
    const swapped = (latest.runsBat % 2 === 1) !== overDone;
    const onStrike = latest.wicketType ? null : swapped ? latest.nonStriker : latest.striker;
    return (
        <table className="tbl">
            <thead>
            <tr><th>Batter</th><th>R</th><th>B</th><th>4s</th><th>6s</th><th>SR</th></tr>
            </thead>
            <tbody>
            {[latest.striker, latest.nonStriker].map((name) => {
                const s = card.batters.find((b) => b.name === name) || NO_BAT;
                const out = latest.wicketType && name === latest.striker;
                return (
                    <tr key={name}>
                        <td>{name}{name === onStrike && "*"}{out && " (out)"}</td>
                        <td><strong>{s.runs}</strong></td>
                        <td>{s.balls}</td><td>{s.fours}</td><td>{s.sixes}</td>
                        <td>{sr(s.runs, s.balls)}</td>
                    </tr>
                );
            })}
            </tbody>
        </table>
    );
}

function Bowling({ latest, card }) {
    const s = card.bowlers.find((b) => b.name === latest.bowler) || NO_BOWL;
    return (
        <table className="tbl">
            <thead>
            <tr><th>Bowler</th><th>O</th><th>M</th><th>R</th><th>W</th><th>ECO</th></tr>
            </thead>
            <tbody>
            <tr>
                <td>{latest.bowler}</td>
                <td>{ovs(s.legal)}</td><td>{s.maidens}</td><td>{s.runs}</td>
                <td><strong>{s.wickets}</strong></td>
                <td>{eco(s.runs, s.legal)}</td>
            </tr>
            </tbody>
        </table>
    );
}

function MatchCard({ balls, status, teams, card }) {
    const latest = balls[0];
    if (status === "loading") return <section className="match"><p>Loading match…</p></section>;
    if (status === "error")
        return (
            <section className="match">
                <p role="alert">Could not load the match.</p>
                <button className="primary" onClick={() => location.reload()}>Retry</button>
            </section>
        );
    if (!latest) return <section className="match"><p>Waiting for the first ball…</p></section>;

    const s = latest.score;
    const batTeam = latest.innings === 1 ? teams.a : teams.b;
    const thisOver = balls.filter((b) => b.innings === latest.innings && b.over === latest.over).reverse();
    const big = latest.wicketType
        ? `Wicket. ${latest.striker} is out.`
        : latest.runsBat >= 4 ? `${latest.runsBat} runs.` : "";

    return (
        <section className="match" aria-label="Live score">
            {status === "reconnecting" && <p role="status" className="banner">Reconnecting… you won't miss a ball</p>}
            <div className="meta">
                <span className="live">LIVE</span>
                <span>{teams.a} vs {teams.b} · T20 · Innings {latest.innings}</span>
            </div>
            <h1 className="big">
                {batTeam} <span>{s.runs}-{s.wickets}</span> <small>({s.overs})</small>
            </h1>
            <p className="crr">CRR: {Number(s.runRate).toFixed(2)}</p>
            <Batting latest={latest} card={card} />
            <Bowling latest={latest} card={card} />
            <div className="over">
                <span>This over</span>
                {thisOver.map((b) => <span key={b.seq} className={"badge sm " + kind(b)}>{label(b)}</span>)}
            </div>
            <p className="sr-only" aria-live="polite">{big && `${big} Score ${s.runs} for ${s.wickets}.`}</p>
        </section>
    );
}

function Scorecard({ card }) {
    if (!card.batters.length) return <p className="empty">No balls yet.</p>;
    return (
        <>
            <h2 className="h">Batting</h2>
            <div className="scroll">
                <table className="tbl">
                    <thead>
                    <tr><th>Batter</th><th>R</th><th>B</th><th>4s</th><th>6s</th><th>SR</th></tr>
                    </thead>
                    <tbody>
                    {card.batters.map((b) => (
                        <tr key={b.name}>
                            <td>{b.name}<div className="sub">{b.isOut ? b.howOut : "not out"}</div></td>
                            <td><strong>{b.runs}</strong></td><td>{b.balls}</td><td>{b.fours}</td><td>{b.sixes}</td>
                            <td>{sr(b.runs, b.balls)}</td>
                        </tr>
                    ))}
                    </tbody>
                </table>
            </div>
            <h2 className="h">Bowling</h2>
            <div className="scroll">
                <table className="tbl">
                    <thead>
                    <tr><th>Bowler</th><th>O</th><th>M</th><th>R</th><th>W</th><th>ECO</th></tr>
                    </thead>
                    <tbody>
                    {card.bowlers.map((b) => (
                        <tr key={b.name}>
                            <td>{b.name}</td><td>{ovs(b.legal)}</td><td>{b.maidens}</td><td>{b.runs}</td>
                            <td><strong>{b.wickets}</strong></td><td>{eco(b.runs, b.legal)}</td>
                        </tr>
                    ))}
                    </tbody>
                </table>
            </div>
        </>
    );
}

function Feed({ balls }) {
    if (!balls.length) return <p className="empty">No balls yet.</p>;
    return (
        <ol className="feed">
            {balls.map((b) => (
                <li key={b.seq}>
                    <div className="ov">{b.over - 1}.{b.ball}</div>
                    <span className={"badge " + kind(b)}>{label(b)}</span>
                    <p>{b.commentary}</p>
                </li>
            ))}
        </ol>
    );
}

function Predict({ latest, board }) {
    const open = latest ? { innings: latest.innings, over: latest.over + 1 } : { innings: 1, over: 1 };
    const [picked, setPicked] = useState(null);
    const [msg, setMsg] = useState("");
    useEffect(() => { setPicked(null); setMsg(""); }, [open.innings, open.over]);

    async function pick(bucket) {
        setMsg("");
        try {
            await api(`/matches/${MATCH}/predictions`, { ...open, bucket });
            setPicked(bucket);
            setMsg(`Saved for over ${open.over}.`);
        } catch (e) {
            setMsg(e.message);
        }
    }
    return (
        <>
            <h2 className="h">Predict runs in over {open.over}</h2>
            <p className="hint">Right bucket: 10 points. Next bucket: 3 points.</p>
            <div className="buckets">
                {["0-5", "6-10", "11+"].map((b) => (
                    <button key={b} aria-pressed={picked === b} onClick={() => pick(b)}>{b}</button>
                ))}
            </div>
            {msg && <p role="status" className="status">{msg}</p>}
            <h2 className="h">Leaderboard</h2>
            {board.length === 0 ? <p className="empty">No scores yet. Predict an over!</p> : (
                <ol className="board">
                    {board.map((r, i) => (
                        <li key={r.userId}><span className="rank">{i + 1}</span>{r.name}<strong>{r.points} pts</strong></li>
                    ))}
                </ol>
            )}
        </>
    );
}

function Chat({ chat }) {
    const [text, setText] = useState("");
    const [error, setError] = useState("");
    async function send(e) {
        e.preventDefault();
        if (!text.trim()) return;
        setError("");
        try {
            await api(`/matches/${MATCH}/chat`, { text });
            setText("");
        } catch (err) {
            setError(err.message);
        }
    }
    return (
        <>
            <ul className="chat" aria-label="Fan chat">
                {chat.length
                    ? chat.map((m, i) => <li key={i}><strong>{m.name}</strong><span>{m.text}</span></li>)
                    : <li className="empty">No messages yet. Say hello!</li>}
            </ul>
            <form onSubmit={send} className="row">
                <label className="sr-only" htmlFor="chat">Message</label>
                <input id="chat" value={text} maxLength={300} placeholder="Type a message" onChange={(e) => setText(e.target.value)} />
                <button className="primary">Send</button>
            </form>
            {error && <p role="alert" className="error">{error}</p>}
        </>
    );
}

function Ask() {
    const [q, setQ] = useState("");
    const [answer, setAnswer] = useState("");
    const [busy, setBusy] = useState(false);
    async function submit(e) {
        e.preventDefault();
        if (!q.trim()) return;
        setBusy(true);
        setAnswer("");
        try {
            setAnswer((await api(`/matches/${MATCH}/ask`, { question: q })).answer);
        } catch (err) {
            setAnswer(err.message);
        } finally {
            setBusy(false);
        }
    }
    return (
        <>
            <h2 className="h">Ask the match</h2>
            <form onSubmit={submit} className="row">
                <label className="sr-only" htmlFor="ask">Ask the match</label>
                <input id="ask" value={q} maxLength={200} placeholder="Who is the top scorer?" onChange={(e) => setQ(e.target.value)} />
                <button className="primary" disabled={busy}>{busy ? "…" : "Ask"}</button>
            </form>
            {answer && <p className="answer" aria-live="polite">{answer}</p>}
        </>
    );
}

function Match({ onLogout }) {
    const [tab, setTab] = useState("feed");
    const [chat, setChat] = useState([]);
    const [board, setBoard] = useState([]);
    const [card, setCard] = useState({ batters: [], bowlers: [] });
    const [teams, setTeams] = useState({ a: "Team A", b: "Team B" });
    const { balls, status } = useMatchFeed(MATCH, (m) => {
        if (m.type === "chat") setChat((l) => [...l, m].slice(-50));
        if (m.type === "leaderboard") setBoard(m.rows);
    });

    const seq = balls[0]?.seq;
    useEffect(() => {
        let off = false;
        api(`/matches/${MATCH}/scorecard`).then((c) => { if (!off) setCard(c); }).catch(() => {});
        return () => { off = true; };
    }, [seq]);

    useEffect(() => {
        api("/matches").then((r) => {
            const m = r.matches.find((x) => x.id === MATCH) || r.matches[0];
            if (m) setTeams({ a: m.team_a, b: m.team_b });
        }).catch(() => {});
        api(`/matches/${MATCH}/chat`).then((r) => setChat(r.messages.reverse())).catch(() => {});
        api(`/matches/${MATCH}/leaderboard`).then((r) => setBoard(r.leaderboard)).catch(() => {});
    }, []);

    const tabs = [["feed", "Commentary"], ["card", "Scorecard"], ["predict", "Predict"], ["chat", "Fan Chat"], ["ask", "Ask AI"]];
    return (
        <>
            <TopBar onLogout={onLogout} />
            <main className="wrap">
                <MatchCard balls={balls} status={status} teams={teams} card={card} />
                <div className="tabs" role="tablist">
                    {tabs.map(([id, text]) => (
                        <button key={id} role="tab" aria-selected={tab === id} onClick={() => setTab(id)}>{text}</button>
                    ))}
                </div>
                <div className="panel">
                    {tab === "feed" && <Feed balls={balls} />}
                    {tab === "card" && <Scorecard card={card} />}
                    {tab === "predict" && <Predict latest={balls[0]} board={board} />}
                    {tab === "chat" && <Chat chat={chat} />}
                    {tab === "ask" && <Ask />}
                </div>
            </main>
        </>
    );
}

export default function App() {
    const [authed, setAuthed] = useState(!!localStorage.getItem("token"));
    if (!authed) return <Login onDone={() => setAuthed(true)} />;
    return <Match onLogout={() => { localStorage.removeItem("token"); setAuthed(false); }} />;
}