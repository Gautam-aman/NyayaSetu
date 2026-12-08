import { useState, useEffect } from "react";
import API from "./api";
import {
  UploadCloud, FileText, Gavel, X, CheckCircle, AlertCircle, Loader2,
  Scale, Sparkles, BookOpen, ArrowRight, LayoutDashboard,
  Menu, ShieldCheck, ChevronRight, Search, History
} from "lucide-react";

const NavItem = ({ id, icon, label, colorClass, activeTab, setActiveTab, setMobileOpen }) => {
  const Icon = icon;
  return (
    <button
      onClick={() => { setActiveTab(id); setMobileOpen(false); }}
      className={`w-full flex items-center gap-3 px-4 py-3.5 rounded-xl text-sm font-medium transition-all duration-300 group ${
        activeTab === id
          ? "bg-slate-800 text-white shadow-lg shadow-black/20 border-l-4 " + colorClass
          : "text-slate-400 hover:bg-slate-800/50 hover:text-slate-100"
      }`}
    >
      <Icon className={`w-5 h-5 transition-colors ${activeTab === id ? "text-white" : "text-slate-500 group-hover:text-slate-300"}`} />
      <span className="tracking-wide">{label}</span>
      {activeTab === id && <ChevronRight className="w-4 h-4 ml-auto opacity-50" />}
    </button>
  );
};

const Sidebar = ({ activeTab, setActiveTab, mobileOpen, setMobileOpen, documents = [] }) => {
  return (
    <>
      {mobileOpen && <div className="fixed inset-0 bg-black/60 z-20 md:hidden backdrop-blur-sm" onClick={() => setMobileOpen(false)} />}

      <aside className={`fixed md:static inset-y-0 left-0 w-72 bg-[#0B1120] text-slate-300 flex flex-col z-30 transform transition-transform duration-300 border-r border-slate-800 shadow-2xl ${
        mobileOpen ? "translate-x-0" : "-translate-x-full md:translate-x-0"
      }`}>

        <div className="p-8 border-b border-slate-800/80">
          <div className="flex items-center gap-3">
            <div className="bg-gradient-to-br from-amber-400 to-amber-700 p-2.5 rounded-lg shadow-lg shadow-amber-900/40">
              <Gavel className="w-6 h-6 text-white" />
            </div>
            <div>
              <h1 className="text-xl font-serif font-bold text-white tracking-tight leading-none">NyaySetu</h1>
              <p className="text-[10px] uppercase tracking-[0.2em] text-amber-500 font-bold mt-1">Legal Intelligence</p>
            </div>
          </div>
        </div>
        <nav className="flex-1 p-6 space-y-2 overflow-y-auto">
          <p className="px-4 text-xs font-bold text-slate-500 uppercase tracking-widest mb-4">Core Modules</p>
          <NavItem activeTab={activeTab} setActiveTab={setActiveTab} setMobileOpen={setMobileOpen} id="chat" icon={LayoutDashboard} label="Research Assistant" colorClass="border-amber-500" />
          <NavItem activeTab={activeTab} setActiveTab={setActiveTab} setMobileOpen={setMobileOpen} id="upload" icon={UploadCloud} label="Evidence Ingestion" colorClass="border-blue-500" />

          <p className="px-4 text-xs font-bold text-slate-500 uppercase tracking-widest mb-4 mt-8">Archives ({documents.length})</p>
          {documents.length > 0 ? (
            <div className="space-y-2 max-h-56 overflow-y-auto pr-1 custom-scrollbar">
              {documents.map((doc) => (
                <div key={doc.id} className="p-2.5 rounded-xl bg-slate-800/60 border border-slate-800 text-xs flex flex-col gap-1">
                  <div className="flex items-center justify-between gap-1">
                    <span className="font-medium text-slate-200 truncate max-w-[130px]" title={doc.title}>{doc.title}</span>
                    <span className={`text-[8px] px-1.5 py-0.5 rounded font-bold uppercase tracking-wider ${
                      doc.status === "COMPLETED" ? "bg-emerald-950/80 text-emerald-400 border border-emerald-700" :
                      doc.status === "FAILED" ? "bg-rose-950/80 text-rose-400 border border-rose-700" :
                      "bg-amber-950/80 text-amber-400 border border-amber-700 animate-pulse"
                    }`}>
                      {doc.status}
                    </span>
                  </div>
                  <span className="text-[10px] text-slate-500 font-mono">{doc.date || "Active Case"}</span>
                </div>
              ))}
            </div>
          ) : (
            <div className="px-4 py-3 rounded-xl border border-dashed border-slate-800 text-slate-600 text-xs text-center">
              No recent case history
            </div>
          )}
        </nav>

        <div className="p-6 border-t border-slate-800/80 bg-[#080d19]">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-full bg-slate-700 flex items-center justify-center text-slate-300 font-serif font-bold border border-slate-600">
              JD
            </div>
            <div>
              <p className="text-sm font-semibold text-white">Junior Associate</p>
              <p className="text-xs text-emerald-500 flex items-center gap-1">
                <ShieldCheck className="w-3 h-3" /> Encrypted
              </p>
            </div>
          </div>
        </div>
      </aside>
    </>
  );
};

const UploadView = ({ onUploadSuccess }) => {
  const [file, setFile] = useState(null);
  const [status, setStatus] = useState("idle");
  const [message, setMessage] = useState("");
  const [isDragging, setIsDragging] = useState(false);

  const handleDrop = (e) => {
    e.preventDefault(); setIsDragging(false);
    if (e.dataTransfer.files?.[0]) validateAndSetFile(e.dataTransfer.files[0]);
  };

  const validateAndSetFile = (f) => {
    if (f.type !== "application/pdf") {
      setStatus("error"); setMessage("Admissibility Error: Only PDF documents are accepted by the registry."); return;
    }
    setFile(f); setStatus("idle"); setMessage("");
  };

  const pollStatus = async (docId, attempts = 0) => {
    if (attempts > 60) {
      setStatus("error");
      setMessage("Processing timeout: Ingestion is taking longer than usual. Please check Archives later.");
      return;
    }
    try {
      const res = await API.get(`/ingest/status/${docId}`);
      const doc = res.data;
      if (doc.status === "COMPLETED") {
        setStatus("success");
        setMessage(`Document "${doc.title}" successfully processed and indexed into the vector vault.`);
        setFile(null);
        if (onUploadSuccess) onUploadSuccess();
      } else if (doc.status === "FAILED") {
        setStatus("error");
        setMessage(`Ingestion Failed: ${doc.errorMessage || "Unknown extraction error"}`);
      } else {
        setStatus("uploading");
        setMessage(`Ingesting "${doc.title}": extracting text & vectorizing chunks...`);
        setTimeout(() => pollStatus(docId, attempts + 1), 2000);
      }
    } catch {
      setStatus("error");
      setMessage("Connection error while checking document processing status.");
    }
  };

  const upload = async () => {
    if (!file) return;
    setStatus("uploading"); setMessage("Uploading evidence to server...");
    const form = new FormData(); form.append("file", file);
    try {
      const res = await API.post("/ingest/upload", form, { timeout: 60000 });
      if (res.data && res.data.id) {
        pollStatus(res.data.id);
      } else {
        setStatus("success"); setMessage("Document uploaded and queued for indexing."); setFile(null);
        if (onUploadSuccess) onUploadSuccess();
      }
    } catch (err) {
      setStatus("error"); setMessage("Ingestion Failed: " + (err?.response?.data?.message || err?.message || "Server timeout or connection failed."));
    }
  };

  return (
    <div className="max-w-4xl mx-auto pt-4 animate-in fade-in zoom-in-95 duration-500">
      <div className="mb-8">
        <h2 className="text-3xl font-serif font-bold text-slate-900">Evidence Ingestion</h2>
        <p className="text-slate-500 mt-1">Securely upload case files for AI analysis and citation indexing.</p>
      </div>

      <div className="bg-white rounded-2xl shadow-xl shadow-slate-200/50 border border-slate-200 overflow-hidden relative group">
        <div className="absolute inset-0 bg-grid-slate-100 [mask-image:linear-gradient(0deg,white,rgba(255,255,255,0.6))] pointer-events-none"></div>

        <div className="p-10 relative z-10">
          {!file ? (
            <div
              onDragOver={(e) => { e.preventDefault(); setIsDragging(true); }}
              onDragLeave={(e) => { e.preventDefault(); setIsDragging(false); }}
              onDrop={handleDrop}
              className={`border-2 border-dashed rounded-xl p-20 text-center transition-all duration-300 ${
                isDragging
                  ? "border-blue-500 bg-blue-50/50 scale-[1.01]"
                  : "border-slate-300 hover:border-slate-400 hover:bg-slate-50/50"
              }`}
            >
              <div className="w-20 h-20 bg-blue-50 rounded-full flex items-center justify-center mx-auto mb-6 border border-blue-100 shadow-sm group-hover:scale-110 transition-transform">
                <UploadCloud className="w-10 h-10 text-blue-600" />
              </div>
              <h3 className="text-xl font-semibold text-slate-800">Drag & Drop Case Files</h3>
              <p className="text-slate-500 mt-2">PDF Only • Max 50MB • <span className="text-blue-600 font-bold cursor-pointer hover:underline">Browse Computer</span></p>
              <input type="file" className="absolute inset-0 opacity-0 cursor-pointer" onChange={(e) => validateAndSetFile(e.target.files[0])} />
            </div>
          ) : (
            <div className="bg-slate-50 border border-slate-200 rounded-xl p-6 flex items-center justify-between shadow-sm">
              <div className="flex items-center gap-5">
                <div className="bg-white p-4 rounded-xl border border-slate-100 shadow-sm">
                  <FileText className="w-8 h-8 text-red-500" />
                </div>
                <div>
                  <p className="font-bold text-slate-800 text-lg">{file.name}</p>
                  <div className="flex items-center gap-3 mt-1">
                    <span className="text-xs font-mono bg-slate-200 text-slate-600 px-2 py-0.5 rounded uppercase">PDF DOCUMENT</span>
                    <span className="text-xs text-slate-400">|</span>
                    <span className="text-xs text-slate-500 font-mono">{(file.size / 1024 / 1024).toFixed(2)} MB</span>
                  </div>
                </div>
              </div>
              {status !== "uploading" && (
                <button onClick={() => setFile(null)} className="p-2 hover:bg-red-50 text-slate-400 hover:text-red-500 rounded-lg transition-colors">
                  <X className="w-6 h-6" />
                </button>
              )}
            </div>
          )}

          <button
            onClick={upload}
            disabled={!file || status === "uploading"}
            className={`w-full mt-8 py-4 rounded-xl flex items-center justify-center gap-3 font-bold tracking-wide transition-all shadow-lg text-sm uppercase ${
              !file
                ? "bg-slate-100 text-slate-400 cursor-not-allowed shadow-none"
                : "bg-[#0B1120] text-white hover:bg-slate-800 hover:shadow-xl hover:-translate-y-0.5"
            }`}
          >
            {status === "uploading" ? <><Loader2 className="animate-spin" /> Processing Evidence...</> : "Ingest Document"}
          </button>
        </div>
      </div>

      <div className={`mt-6 p-4 rounded-xl flex items-center gap-3 border transition-all duration-500 transform ${
         status !== "idle" ? "opacity-100 translate-y-0" : "opacity-0 -translate-y-2 pointer-events-none"
      } ${
         status === "success" ? "bg-emerald-50 border-emerald-100 text-emerald-800" :
         status === "error" ? "bg-red-50 border-red-100 text-red-800" :
         "bg-blue-50 border-blue-100 text-blue-800"
      }`}>
         {status === "success" && <CheckCircle className="w-5 h-5" />}
         {status === "error" && <AlertCircle className="w-5 h-5" />}
         {status === "uploading" && <Loader2 className="w-5 h-5 animate-spin" />}
         <span className="font-medium font-serif">{message}</span>
      </div>
    </div>
  );
};


const ChatView = () => {
  const [query, setQuery] = useState("");
  const [answer, setAnswer] = useState("");
  const [sources, setSources] = useState([]);
  const [loading, setLoading] = useState(false);

  const ask = async () => {
    if (!query.trim()) return;
    setLoading(true); setAnswer(""); setSources([]);
    try {
      const res = await API.post("/rag/query", { query });
      setAnswer(res.data.answer || "No legal context found.");
      setSources(res.data.sources || []);
    } catch { setAnswer("Connection Error: Unable to consult the legal database."); }
    finally { setLoading(false); }
  };

  return (
    <div className="max-w-6xl mx-auto h-full flex flex-col pt-2">
      <div className="mb-6 flex items-end justify-between">
        <div>
          <h2 className="text-3xl font-serif font-bold text-slate-900">Legal Research</h2>
          <p className="text-slate-500 mt-1">AI-Powered Jurisprudence & Precedent Analysis</p>
        </div>
      </div>

      <div className="flex-1 overflow-y-auto pr-2 pb-20 custom-scrollbar">

        <div className="bg-white rounded-2xl shadow-lg border border-slate-200 focus-within:ring-2 ring-amber-500/20 transition-all duration-300 relative overflow-hidden">
          <div className="absolute top-0 left-0 w-1 h-full bg-amber-500"></div>
          <textarea
            placeholder="Describe the legal situation (e.g., 'What are the precedents for medical negligence regarding informed consent?')"
            className="w-full p-6 pl-8 h-36 text-lg text-slate-800 focus:outline-none resize-none font-medium placeholder:text-slate-300 bg-transparent"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
          <div className="bg-slate-50/80 p-3 flex justify-between items-center border-t border-slate-100 backdrop-blur-sm">
            <div className="flex items-center gap-2 pl-4">
              <Sparkles className="w-4 h-4 text-amber-500" />
              <span className="text-xs font-bold text-slate-400 uppercase tracking-widest">Model: Llama-3.1-Legal</span>
            </div>
            <button
              onClick={ask}
              disabled={loading || !query.trim()}
              className={`flex items-center gap-2 px-8 py-2.5 rounded-xl font-bold text-sm shadow-lg transition-all transform ${
                loading ? "bg-slate-200 text-slate-500 scale-95" : "bg-[#0B1120] text-white hover:bg-black hover:scale-105"
              }`}
            >
              {loading ? <Loader2 className="animate-spin w-4 h-4" /> : <>ANALYZE <ArrowRight className="w-4 h-4" /></>}
            </button>
          </div>
        </div>


        {(answer || loading) && (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 mt-8 animate-in fade-in slide-in-from-bottom-4 duration-700">


            <div className="lg:col-span-8 space-y-4">
              <div className="flex items-center gap-2 mb-2">
                <Scale className="w-5 h-5 text-amber-600" />
                <span className="text-sm font-bold text-slate-700 font-serif">GENERATED LEGAL OPINION</span>
              </div>

              <div className="bg-white p-8 rounded-2xl shadow-xl shadow-slate-200/50 border border-slate-200 relative">
                 {loading ? (
                   <div className="space-y-6 animate-pulse">
                     <div className="h-4 bg-slate-100 rounded w-full"></div>
                     <div className="h-4 bg-slate-100 rounded w-5/6"></div>
                     <div className="h-4 bg-slate-100 rounded w-full"></div>
                     <div className="h-4 bg-slate-100 rounded w-4/6"></div>
                   </div>
                 ) : (
                   <div className="prose prose-slate max-w-none text-slate-700 leading-relaxed font-serif text-lg">
                     {answer}
                   </div>
                 )}
              </div>
            </div>


            <div className="lg:col-span-4 space-y-4">
               <div className="flex items-center gap-2 mb-2">
                 <BookOpen className="w-5 h-5 text-blue-700" />
                 <span className="text-sm font-bold text-slate-700 font-serif">CITATIONS & EVIDENCE</span>
               </div>

               {loading ? (
                  [1, 2, 3].map((i) => <div key={i} className="h-24 bg-slate-100 rounded-xl animate-pulse"></div>)
               ) : (
                 sources.length > 0 ? (
                   <div className="space-y-3">
                     {sources.map((s, i) => (
                       <div key={i} className="bg-white hover:bg-blue-50/30 p-5 rounded-xl border border-slate-200 hover:border-blue-200 hover:shadow-md transition-all group cursor-pointer">
                         <div className="flex justify-between items-center mb-3">
                           <span className="text-[10px] font-bold bg-slate-100 text-slate-600 px-2 py-1 rounded uppercase tracking-wider border border-slate-200">Exhibit {i+1}</span>
                           <span className="text-[10px] font-mono text-blue-700 font-bold bg-blue-50 px-2 py-1 rounded border border-blue-100">
                             {s.score != null ? `${(s.score * 100).toFixed(1)}% MATCH` : "RELEVANT"}
                           </span>
                         </div>
                         <p className="text-sm text-slate-600 italic font-serif leading-6 line-clamp-3 group-hover:text-slate-900 border-l-2 border-slate-200 pl-3 group-hover:border-blue-300">
                           "{s.text}"
                         </p>
                       </div>
                     ))}
                   </div>
                 ) : (
                   <div className="p-6 bg-slate-50 rounded-xl border border-dashed border-slate-300 text-center text-slate-400 text-sm">
                     No direct citations found in the vector database.
                   </div>
                 )
               )}
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default function LegalDashboard() {
  const [activeTab, setActiveTab] = useState("chat");
  const [mobileOpen, setMobileOpen] = useState(false);
  const [documents, setDocuments] = useState([]);

  const loadDocuments = async () => {
    try {
      const res = await API.get("/ingest/documents");
      setDocuments(res.data || []);
    } catch (err) {
      console.error("Failed to load documents", err);
    }
  };

  useEffect(() => {
    let active = true;
    API.get("/ingest/documents")
      .then((res) => {
        if (active) setDocuments(res.data || []);
      })
      .catch((err) => console.error("Failed to load documents", err));
    return () => {
      active = false;
    };
  }, []);

  return (
    <div className="flex h-screen bg-[#F8FAFC] font-sans overflow-hidden selection:bg-amber-100 selection:text-amber-900">
      <Sidebar
        activeTab={activeTab}
        setActiveTab={setActiveTab}
        mobileOpen={mobileOpen}
        setMobileOpen={setMobileOpen}
        documents={documents}
      />

      <div className="flex-1 flex flex-col h-full relative w-full">

        <div className="md:hidden bg-[#0B1120] text-white p-4 flex items-center justify-between shadow-md z-20">
          <div className="flex items-center gap-2">
            <Gavel className="w-5 h-5 text-amber-500" />
            <span className="font-serif font-bold tracking-tight">NyaySetu AI</span>
          </div>
          <button onClick={() => setMobileOpen(true)}><Menu className="w-6 h-6" /></button>
        </div>


        <main className="flex-1 p-4 md:p-8 lg:p-10 overflow-hidden relative">

           <div className="absolute top-0 right-0 w-[500px] h-[500px] bg-blue-100/40 rounded-full blur-3xl -z-10 pointer-events-none translate-x-1/2 -translate-y-1/2"></div>

           {activeTab === "chat" ? (
             <ChatView />
           ) : (
             <UploadView onUploadSuccess={loadDocuments} />
           )}
        </main>
      </div>
    </div>
  );
}