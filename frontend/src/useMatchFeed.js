import { useEffect, useRef, useState } from "react";

export function useMatchFeed(matchId, onExtra) {
  const [balls, setBalls] = useState([]); // newest first
  const [status, setStatus] = useState("loading");
  const lastSeq = useRef(0);
  const extra = useRef(onExtra);
  extra.current = onExtra;

  useEffect(() => {
    let ws, retry, watchdog, stopped = false, wait = 500;

    function drop() {
      clearTimeout(watchdog);
      ws.onclose = ws.onmessage = null;
      ws.close();
      if (stopped) return;
      setStatus("reconnecting");
      retry = setTimeout(connect, wait);
      wait = Math.min(wait * 2, 8000);
    }
    function alive() {
      clearTimeout(watchdog);
      watchdog = setTimeout(drop, 10000); // balls come every 2 s
    }
    function connect() {
      const scheme = location.protocol === "https:" ? "wss" : "ws";
      ws = new WebSocket(`${scheme}://${location.host}/ws?matchId=${matchId}&since=${lastSeq.current}`);
      ws.onopen = () => { setStatus("live"); wait = 500; };
      ws.onclose = drop;
      ws.onmessage = (event) => {
        alive();
        const m = JSON.parse(event.data);
        if (m.type === "ball") {
          if (m.seq <= lastSeq.current) return;
          lastSeq.current = m.seq;
          setBalls((list) => [m, ...list].slice(0, 60));
        } else if (m.type === "commentary") {
          setBalls((list) => list.map((b) => (b.seq === m.ballSeq ? { ...b, commentary: m.text } : b)));
        } else {
          extra.current?.(m);
        }
      };
      alive();
    }

    fetch(`/api/matches/${matchId}`)
      .then((r) => (r.ok ? r.json() : Promise.reject()))
      .then((snapshot) => {
        if (stopped) return;
        setBalls(snapshot.recentBalls);
        lastSeq.current = snapshot.lastSeq;
        connect();
      })
      .catch(() => setStatus("error"));

    return () => {
      stopped = true;
      clearTimeout(retry);
      clearTimeout(watchdog);
      if (ws) { ws.onclose = ws.onmessage = null; ws.close(); }
    };
  }, [matchId]);

  return { balls, status };
}