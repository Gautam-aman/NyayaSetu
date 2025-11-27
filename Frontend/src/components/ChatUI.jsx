import { useState } from "react";
import API from "../api";

export default function ChatUI() {
  const [query, setQuery] = useState("");
  const [answer, setAnswer] = useState("");
  const [sources, setSources] = useState([]);
  const [loading, setLoading] = useState(false);

  const ask = async () => {
    if (!query.trim()) return;

    setLoading(true);
    setAnswer("Loading...");
    setSources([]);

    try {
      const res = await API.post("/rag/query", { query });
      setAnswer(res.data.answer || "No answer returned.");
      setSources(res.data.sources || []);
    } catch (e) {
      setAnswer(" Something went wrong");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="p-4 bg-white rounded-xl shadow">
      <h2 className="text-xl font-semibold mb-3">Legal RAG Search</h2>

      <textarea
        placeholder="Ask a legal question..."
        className="border p-3 rounded w-full h-28"
        value={query}
        onChange={(e) => setQuery(e.target.value)}
      />

      <button
        onClick={ask}
        disabled={loading}
        className={`mt-3 px-4 py-2 rounded text-white ${
          loading ? "bg-gray-500 cursor-not-allowed" : "bg-green-600 hover:bg-green-700"
        }`}
      >
        {loading ? "Searching..." : "Ask"}
      </button>

      <div className="mt-6">
        <h3 className="font-semibold text-lg">Answer</h3>
        <p className="mt-2 whitespace-pre-wrap">{answer}</p>
      </div>

      {sources.length > 0 && (
        <div className="mt-6">
          <h3 className="font-semibold text-lg">Sources</h3>
          <ul className="mt-2 space-y-2">
            {sources.map((s, i) => (
              <li key={i} className="p-3 bg-gray-100 rounded">
                <b>[S{i + 1}]</b> Score: {s.score?.toFixed(4)}
                <p className="text-sm text-gray-700 mt-1">
                  {s.text?.slice(0, 200)}...
                </p>
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}
