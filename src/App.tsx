import { useMemo, useState } from 'react';
import {
  Check,
  Copy,
  Disc3,
  Download,
  FileCode2,
  FolderOpen,
  Package,
  Search,
  Sliders,
  Terminal,
} from 'lucide-react';
import { PROJECT_FILES, type ProjectFileEntry } from './projectFiles';

export default function App() {
  const [query, setQuery] = useState('');
  const [selectedPath, setSelectedPath] = useState<string>(
    'VoidMusic/app/build.gradle.kts'
  );
  const [copiedKey, setCopiedKey] = useState<string | null>(null);

  const filteredFiles = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return PROJECT_FILES;
    return PROJECT_FILES.filter(
      (f) =>
        f.path.toLowerCase().includes(q) ||
        f.content.toLowerCase().includes(q)
    );
  }, [query]);

  const activeFile: ProjectFileEntry = useMemo(() => {
    return (
      PROJECT_FILES.find((f) => f.path === selectedPath) ?? PROJECT_FILES[0]
    );
  }, [selectedPath]);

  const totalBytes = useMemo(
    () => PROJECT_FILES.reduce((acc, f) => acc + f.size, 0),
    []
  );

  const copyText = (text: string, key: string) => {
    navigator.clipboard.writeText(text);
    setCopiedKey(key);
    setTimeout(() => setCopiedKey(null), 1600);
  };

  return (
    <div className="min-h-screen bg-[#080808] text-zinc-100 flex flex-col">
      <header className="border-b border-zinc-800/80 bg-[#0d0d14]/90 backdrop-blur sticky top-0 z-20">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 py-4 flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div className="w-11 h-11 rounded-2xl bg-gradient-to-br from-purple-600/30 to-rose-600/25 border border-purple-500/40 flex items-center justify-center text-purple-300 shadow-lg shadow-purple-950/40">
              <Disc3 className="w-6 h-6" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h1 className="text-lg font-bold tracking-tight text-white">
                  VOID MUSIC
                </h1>
                <span className="text-[10px] font-bold uppercase tracking-wider px-2 py-0.5 rounded-md bg-rose-500/15 text-rose-400 border border-rose-500/30">
                  Android Studio Project
                </span>
              </div>
              <p className="text-xs text-zinc-400">
                com.voidmusic.player · Kotlin + Jetpack Compose + Media3 + Room + DataStore · {PROJECT_FILES.length} files ({(totalBytes / 1024).toFixed(1)} KB)
              </p>
            </div>
          </div>

          <a
            href="/VoidMusic.zip"
            download="VoidMusic.zip"
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-gradient-to-r from-purple-600 to-violet-600 hover:from-purple-500 hover:to-violet-500 text-white text-sm font-semibold transition-all shadow-lg shadow-purple-900/40"
          >
            <Download className="w-4 h-4" />
            Download VoidMusic.zip
          </a>
        </div>
      </header>

      <div className="max-w-7xl w-full mx-auto px-4 sm:px-6 py-5 grid grid-cols-1 lg:grid-cols-12 gap-5 flex-1">
        <aside className="lg:col-span-4 flex flex-col gap-4">
          <div className="rounded-2xl bg-[#101016] border border-zinc-800/80 p-4 space-y-3">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-zinc-400">
                <Terminal className="w-4 h-4 text-purple-400" />
                Gradle Build Commands
              </div>
              <span className="inline-flex items-center gap-1 text-[11px] text-purple-300">
                <Sliders className="w-3.5 h-3.5" />
                API 26–35
              </span>
            </div>

            {[
              { label: 'Debug APK', cmd: './gradlew assembleDebug', id: 'debug' },
              { label: 'Release APK', cmd: './gradlew assembleRelease', id: 'release' },
            ].map((item) => (
              <div
                key={item.id}
                className="rounded-xl bg-[#080808] border border-zinc-800/80 px-3 py-2 flex items-center justify-between gap-2"
              >
                <div className="min-w-0">
                  <div className="text-[11px] text-zinc-400">{item.label}</div>
                  <code className="text-xs text-purple-300 font-mono truncate block">
                    {item.cmd}
                  </code>
                </div>
                <button
                  type="button"
                  onClick={() => copyText(item.cmd, item.id)}
                  className="p-1.5 rounded-lg hover:bg-zinc-800 text-zinc-400 hover:text-white transition-colors"
                  title="Copy command"
                >
                  {copiedKey === item.id ? (
                    <Check className="w-4 h-4 text-emerald-400" />
                  ) : (
                    <Copy className="w-4 h-4" />
                  )}
                </button>
              </div>
            ))}

            <p className="text-xs text-zinc-400 leading-relaxed">
              Source files live in <code className="text-zinc-300">VoidMusic/</code>. Unzip and open in Android Studio (JDK 17, Android SDK 35) or build directly with the bundled Gradle wrapper.
            </p>
          </div>

          <div className="rounded-2xl bg-[#101016] border border-zinc-800/80 flex flex-col overflow-hidden flex-1 min-h-[420px] max-h-[620px]">
            <div className="p-3 border-b border-zinc-800/80 space-y-2">
              <div className="flex items-center justify-between text-xs font-semibold text-zinc-300">
                <span className="flex items-center gap-1.5">
                  <FolderOpen className="w-4 h-4 text-purple-400" />
                  Project Files ({filteredFiles.length})
                </span>
                <span className="flex items-center gap-1 text-zinc-400">
                  <Package className="w-3.5 h-3.5" />
                  Gradle 8.9
                </span>
              </div>
              <div className="relative">
                <Search className="w-3.5 h-3.5 text-zinc-500 absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  placeholder="Filter files or code..."
                  className="w-full rounded-xl bg-[#080808] border border-zinc-800 pl-8 pr-3 py-1.5 text-xs text-zinc-200 placeholder:text-zinc-500 focus:outline-none focus:border-purple-500"
                />
              </div>
            </div>

            <div className="overflow-y-auto flex-1 p-2 space-y-0.5">
              {filteredFiles.map((file) => {
                const isSelected = file.path === activeFile?.path;
                const shortPath = file.path.replace(/^VoidMusic\//, '');
                return (
                  <button
                    key={file.path}
                    type="button"
                    onClick={() => setSelectedPath(file.path)}
                    className={`w-full text-left px-2.5 py-1.5 rounded-lg text-xs font-mono flex items-center justify-between gap-2 transition-colors ${
                      isSelected
                        ? 'bg-purple-600/20 text-purple-200 border border-purple-500/35'
                        : 'text-zinc-400 hover:bg-zinc-800/60 hover:text-zinc-200'
                    }`}
                  >
                    <span className="truncate flex items-center gap-2">
                      <FileCode2 className="w-3.5 h-3.5 shrink-0 opacity-70" />
                      <span className="truncate">{shortPath}</span>
                    </span>
                    <span className="text-[10px] text-zinc-500 shrink-0">
                      {file.size >= 1024
                        ? `${(file.size / 1024).toFixed(1)}K`
                        : `${file.size}B`}
                    </span>
                  </button>
                );
              })}
            </div>
          </div>
        </aside>

        <main className="lg:col-span-8 rounded-2xl bg-[#101016] border border-zinc-800/80 flex flex-col overflow-hidden min-h-[540px] max-h-[820px]">
          <div className="px-4 py-3 border-b border-zinc-800/80 flex items-center justify-between gap-3 bg-[#14141d]">
            <div className="min-w-0">
              <div className="text-xs font-mono text-zinc-200 truncate">
                {activeFile?.path}
              </div>
              <div className="text-[11px] text-zinc-500">
                {activeFile?.size.toLocaleString()} bytes
              </div>
            </div>
            {activeFile && !activeFile.binary && (
              <button
                type="button"
                onClick={() => copyText(activeFile.content, 'file')}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-zinc-800 hover:bg-zinc-700 text-xs text-zinc-200 transition-colors shrink-0"
              >
                {copiedKey === 'file' ? (
                  <>
                    <Check className="w-3.5 h-3.5 text-emerald-400" />
                    Copied
                  </>
                ) : (
                  <>
                    <Copy className="w-3.5 h-3.5" />
                    Copy File
                  </>
                )}
              </button>
            )}
          </div>

          <div className="flex-1 overflow-auto p-4 bg-[#080808]">
            {activeFile?.binary ? (
              <div className="h-full flex flex-col items-center justify-center text-center text-zinc-400 gap-2 p-8">
                <Package className="w-10 h-10 text-purple-400" />
                <p className="text-sm font-medium text-zinc-200">
                  Binary Gradle Wrapper JAR ({activeFile.size.toLocaleString()} bytes)
                </p>
                <p className="text-xs max-w-md">
                  Included inside VoidMusic.zip so ./gradlew assembleDebug and ./gradlew assembleRelease run out of the box without installing Gradle globally.
                </p>
              </div>
            ) : (
              <pre className="text-xs font-mono text-zinc-200 leading-relaxed whitespace-pre overflow-x-auto">
                {activeFile?.content}
              </pre>
            )}
          </div>
        </main>
      </div>
    </div>
  );
}
