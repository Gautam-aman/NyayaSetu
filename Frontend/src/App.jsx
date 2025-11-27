import FileUpload from "./components/FileUpload";
import ChatUI from "./components/ChatUI";

export default function App() {
  return (
    <div className="max-w-5xl mx-auto p-6">
      <h1 className="text-3xl font-bold text-center mb-6">
        NyaySetu
      </h1>

      <div className="grid gap-6">
        <FileUpload />
        <ChatUI />
      </div>
    </div>
  );
}

