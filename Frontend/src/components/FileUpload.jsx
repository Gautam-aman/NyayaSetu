import { useState } from "react";
import API from "../api";

export default function FileUpload() {
  const [file, setFile] = useState(null);
  const [status, setStatus] = useState("");

  const upload = async () => {
    if (!file) {
      setStatus("Please select a file");
      return;
    }

    const form = new FormData();
    form.append("file", file);

    try {
      await API.post("/ingest/upload", form, {
        headers: { "Content-Type": "multipart/form-data" },
      });
      setStatus(" Uploaded successfully. Ingestion started.");
    } catch (e) {
      setStatus("Upload failed");
    }
  };

  return (
    <div className="p-4 bg-white rounded-xl shadow">
      <h2 className="text-xl font-semibold mb-2">Upload Judgment PDF</h2>

      <input
        type="file"
        className="border p-2 rounded w-full"
        onChange={(e) => setFile(e.target.files[0])}
      />

      <button
        onClick={upload}
        className="mt-3 bg-blue-600 text-white px-4 py-2 rounded hover:bg-blue-700"
      >
        Upload
      </button>

      <p className="mt-2 text-sm text-gray-600">{status}</p>
    </div>
  );
}
