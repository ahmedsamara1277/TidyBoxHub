import os
import sys
import gc
import json
import time
import uuid
import shutil
import hashlib
import platform
import threading
import subprocess
import plistlib
from datetime import datetime
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor, as_completed
from collections import defaultdict
import tkinter as tk
from tkinter import ttk, filedialog, messagebox, scrolledtext

try:
    import fitz  # PyMuPDF
    PYMUPDF_AVAILABLE = True
except ImportError:
    PYMUPDF_AVAILABLE = False

RULE_TYPES = ("كلمات مفتاحية في الاسم", "امتدادات الملفات", "جزء من المسار")
UNMATCHED_KEEP = "إبقاء الملفات غير المطابقة في مكانها"
UNMATCHED_OTHER = "نقل الملفات غير المطابقة إلى مجلد Other_Files"
LEGAL_KEYWORDS = ("حكم", "طعن", "قضية", "استئناف", "نقض", "دعوى", "عقد", "هوية", "جواز", "توكيل", "مذكرة")
MEDIA_EXTS = {".jpg", ".jpeg", ".png", ".webp", ".heic", ".bmp", ".tif", ".tiff", ".mp4", ".mp3", ".wav"}
IMAGE_EXTS = {".jpg", ".jpeg", ".png", ".webp", ".bmp", ".gif", ".heic", ".heif", ".tif", ".tiff"}
DEDUP_MODES = ("تطابق تام للملفات (BLAKE2b)", "فحص الصور المتطابقة بصريًا (dHash)")
SIMILARITY_THRESHOLDS = {
    "98%+ (تطابق بصري شبه تام)": 1,
    "95%+ (موصى به — صور مضغوطة)": 3,
    "90%+ (صور متقاربة)": 6,
    "85%+ (تشابه واسع)": 10,
}

JOURNAL_DIR = os.path.join(os.path.expanduser("~"), ".tidyboxhub")
JOURNAL_FILE = os.path.join(JOURNAL_DIR, "undo_journal.json")


def safe_fs_path(path: str) -> str:
    """Handle Windows long paths (>260 chars) safely while keeping macOS/Linux paths clean."""
    norm = os.path.normpath(path)
    if platform.system() == "Windows" and not norm.startswith("\\\\?\\") and len(norm) >= 240:
        return "\\\\?\\" + os.path.abspath(norm)
    return norm


class MultiFolderPicker(ttk.LabelFrame):
    """Multi-folder selector supporting simultaneous processing across multiple roots."""

    def __init__(self, master, title, log_fn=None):
        super().__init__(master, text=title, padding=8)
        self.log_fn = log_fn or (lambda _msg: None)
        self.listbox = tk.Listbox(self, height=4, selectmode=tk.EXTENDED, font=("Segoe UI", 10))
        self.listbox.pack(side=tk.RIGHT, fill=tk.BOTH, expand=True, padx=(0, 8))

        btns = ttk.Frame(self)
        btns.pack(side=tk.LEFT, fill=tk.Y)
        ttk.Button(btns, text="➕ إضافة مجلد", command=self.add_folder).pack(fill=tk.X, pady=2)
        ttk.Button(btns, text="➖ إزالة المحدد", command=self.remove_selected).pack(fill=tk.X, pady=2)
        ttk.Button(btns, text="🗑️ تفريغ القائمة", command=self.clear_all).pack(fill=tk.X, pady=2)

    def add_folder(self):
        folder = filedialog.askdirectory(title="اختر مجلدًا للإضافة")
        if folder and folder not in self.listbox.get(0, tk.END):
            self.listbox.insert(tk.END, folder)
            self.log_fn(f"[+] تمت إضافة المجلد: {folder}")
        elif folder:
            self.log_fn(f"[!] المجلد موجود بالفعل في القائمة: {folder}")

    def remove_selected(self):
        for index in reversed(self.listbox.curselection()):
            self.listbox.delete(index)

    def clear_all(self):
        self.listbox.delete(0, tk.END)

    def get_folders(self):
        return list(self.listbox.get(0, tk.END))


class MultiPdfFilePicker(ttk.LabelFrame):
    """Individual PDF selector supporting picking 1 or multiple PDF files directly without attaching an entire folder."""

    def __init__(self, master, title, log_fn=None):
        super().__init__(master, text=title, padding=8)
        self.log_fn = log_fn or (lambda _msg: None)
        self.listbox = tk.Listbox(self, height=3, selectmode=tk.EXTENDED, font=("Segoe UI", 10))
        self.listbox.pack(side=tk.RIGHT, fill=tk.BOTH, expand=True, padx=(0, 8))

        btns = ttk.Frame(self)
        btns.pack(side=tk.LEFT, fill=tk.Y)
        ttk.Button(btns, text="📄 إضافة ملف PDF", command=self.add_pdfs).pack(fill=tk.X, pady=2)
        ttk.Button(btns, text="➖ إزالة المحدد", command=self.remove_selected).pack(fill=tk.X, pady=2)
        ttk.Button(btns, text="🗑️ تفريغ الملفات", command=self.clear_all).pack(fill=tk.X, pady=2)

    def add_pdfs(self):
        files = filedialog.askopenfilenames(title="اختر ملف PDF واحدًا أو أكثر", filetypes=[("PDF Files", "*.pdf")])
        existing = set(self.listbox.get(0, tk.END))
        for f in files:
            if f and f not in existing:
                self.listbox.insert(tk.END, f)
                existing.add(f)
                self.log_fn(f"[+] تمت إضافة ملف PDF: {os.path.basename(f)}")

    def remove_selected(self):
        for index in reversed(self.listbox.curselection()):
            self.listbox.delete(index)

    def clear_all(self):
        self.listbox.delete(0, tk.END)

    def get_files(self):
        return list(self.listbox.get(0, tk.END))


class FileCraftDesktopApp(tk.Tk):
    def __init__(self):
        super().__init__()
        self.title("TidyBoxHub — هندسة الملفات الذكية (Windows & macOS)")
        self.geometry("1120x780")
        self.minsize(920, 650)
        self._load_window_icon()

        self.style = ttk.Style()
        available_themes = self.style.theme_names()
        if "clam" in available_themes:
            self.style.theme_use("clam")

        self.stop_event = threading.Event()
        self.worker_busy = threading.Lock()
        self._worker_lock_held = False
        self.active_roots = []
        self.cleanup_empty_after_stop = False

        self.dry_run_var = tk.BooleanVar(value=True)
        self.undo_batches = self._load_undo_journal()

        self._configure_styles()
        self.create_header()
        self.create_console()
        self.create_tabs()
        self.protocol("WM_DELETE_WINDOW", self._on_close)

    def _load_window_icon(self):
        try:
            base_dir = getattr(sys, "_MEIPASS", os.path.dirname(os.path.abspath(__file__)))
            png_path = os.path.join(base_dir, "tidyboxhub_icon.png")
            ico_path = os.path.join(base_dir, "tidyboxhub_icon.ico")
            if os.path.isfile(png_path):
                self._app_icon_img = tk.PhotoImage(file=png_path)
                self.iconphoto(True, self._app_icon_img)
            if platform.system() == "Windows" and os.path.isfile(ico_path):
                try:
                    self.iconbitmap(ico_path)
                except Exception:
                    pass
        except Exception:
            pass

    def _configure_styles(self):
        self.configure(bg="#F4F7FA")
        self.style.configure("TFrame", background="#F4F7FA")
        self.style.configure("TLabelframe", background="#F4F7FA")
        self.style.configure("TLabelframe.Label", background="#F4F7FA", foreground="#0F172A", font=("Arial", 10, "bold"))
        self.style.configure("TLabel", background="#F4F7FA", foreground="#0F172A")
        self.style.configure("TCheckbutton", background="#F4F7FA", foreground="#0F172A")
        self.style.configure("TRadiobutton", background="#F4F7FA", foreground="#0F172A")
        self.style.configure("Accent.TButton", font=("Arial", 10, "bold"))

    # ---------------------------------------------------------------------
    # Header + Global Controls (Dry-Run, Undo Journal, Stop, New Operation)
    # ---------------------------------------------------------------------
    def create_header(self):
        header_frame = ttk.Frame(self, padding=(12, 10))
        header_frame.pack(fill=tk.X)

        title_box = ttk.Frame(header_frame)
        title_box.pack(side=tk.RIGHT)
        ttk.Label(
            title_box,
            text="TidyBoxHub — هندسة ذكية لملفاتك بخصوصية محلية 100%",
            font=("Arial", 15, "bold"),
            foreground="#2563EB"
        ).pack(anchor="e")
        ttk.Label(
            title_box,
            text=f"Private File Engineering • Zero Cloud Uploads • {platform.system()}",
            font=("Arial", 9),
            foreground="#475569"
        ).pack(anchor="e")

        controls = ttk.Frame(header_frame)
        controls.pack(side=tk.LEFT)

        self.stop_btn = ttk.Button(
            controls,
            text="⏹ إيقاف العملية الحالية",
            command=self.request_stop,
            state=tk.DISABLED
        )
        self.stop_btn.pack(side=tk.LEFT, padx=4)

        self.new_op_btn = ttk.Button(
            controls,
            text="🔄 بدء عملية جديدة",
            command=self.start_new_operation
        )
        self.new_op_btn.pack(side=tk.LEFT, padx=4)

        self.undo_btn = ttk.Button(
            controls,
            text=f"↩️ سجل التراجع ({len(self.undo_batches)})",
            command=self.open_undo_dialog
        )
        self.undo_btn.pack(side=tk.LEFT, padx=4)

        ttk.Checkbutton(
            controls,
            text="🛡️ وضع المعاينة الآمنة (Dry-Run)",
            variable=self.dry_run_var
        ).pack(side=tk.LEFT, padx=8)

    def _on_close(self):
        if self.worker_busy.locked() or getattr(self, "_worker_lock_held", False):
            if not messagebox.askyesno(
                "عملية جارية",
                "هناك عملية ما زالت تعمل.\nهل تريد إيقافها وإغلاق التطبيق؟",
            ):
                return
            self.stop_event.set()
        try:
            self._save_undo_journal()
        except Exception:
            pass
        self.destroy()

    def request_stop(self):
        self.stop_event.set()
        self.log("[⏹] تم طلب الإيقاف... سيتم إنهاء العملية الحالية بأمان.")
        if self.cleanup_empty_after_stop:
            threading.Thread(target=self._stop_cleanup_empty, daemon=True).start()

    def _stop_cleanup_empty(self):
        time.sleep(1.0)
        removed = 0
        for root in self.active_roots:
            removed += self._delete_empty_dirs(root)
        if removed:
            self.log(f"[🧹] بعد الإيقاف: تم حذف {removed} مجلد فارغ.")
        self.cleanup_empty_after_stop = False

    def start_new_operation(self):
        if self.worker_busy.locked() and not self.stop_event.is_set():
            self.log("[!] توجد عملية جارية. اضغط 'إيقاف' أولًا ثم 'بدء عملية جديدة'.")
            return
        self.stop_event.clear()
        self.active_roots = []
        self.log("[🔄] تمت إعادة التعيين. يمكنك الآن بدء عملية جديدة.")

    def set_busy(self, busy):
        def _update():
            try:
                if busy:
                    self.stop_btn.configure(state=tk.NORMAL)
                else:
                    self.stop_btn.configure(state=tk.DISABLED)
            except tk.TclError:
                pass
        # Lock is acquired in run_in_thread; only release here when finishing.
        if not busy:
            if getattr(self, "_worker_lock_held", False) or self.worker_busy.locked():
                try:
                    self.worker_busy.release()
                except RuntimeError:
                    pass
                self._worker_lock_held = False
        self.after(0, _update)

    def create_tabs(self):
        self.notebook = ttk.Notebook(self)
        self.notebook.pack(fill=tk.BOTH, expand=True, padx=12, pady=4)

        self.tab_dedup = ttk.Frame(self.notebook, padding=14)
        self.notebook.add(self.tab_dedup, text=" 🗑️ إزالة التكرارات ")
        self.setup_dedup_tab()

        self.tab_sort = ttk.Frame(self.notebook, padding=14)
        self.notebook.add(self.tab_sort, text=" 📂 الفرز والتصنيف ")
        self.setup_sort_tab()

        self.tab_pdf = ttk.Frame(self.notebook, padding=14)
        self.notebook.add(self.tab_pdf, text=" 📄 معالجة الـ PDF ")
        self.setup_pdf_tab()

        self.tab_cleanup = ttk.Frame(self.notebook, padding=14)
        self.notebook.add(self.tab_cleanup, text=" 🧹 التنظيف والتسطيح ")
        self.setup_cleanup_tab()

        self.tab_rules = ttk.Frame(self.notebook, padding=14)
        self.notebook.add(self.tab_rules, text=" 🧭 فرز حسب قواعد مخصصة ")
        self.setup_rules_tab()

        self.tab_uninstall = ttk.Frame(self.notebook, padding=14)
        self.notebook.add(self.tab_uninstall, text=" 🧨 إلغاء تثبيت عميق (macOS) ")
        self.setup_uninstall_tab()

    def create_console(self):
        console_frame = ttk.LabelFrame(self, text="سجل العمليات المباشر (Console Log)", padding=6)
        console_frame.pack(side=tk.BOTTOM, fill=tk.X, expand=False, padx=12, pady=(4, 10))

        toolbar = ttk.Frame(console_frame)
        toolbar.pack(fill=tk.X, pady=(0, 4))
        ttk.Button(toolbar, text="🧹 مسح السجل", command=self.clear_console).pack(side=tk.LEFT)

        self.log_area = scrolledtext.ScrolledText(
            console_frame,
            height=7,
            font=("Consolas" if platform.system() == "Windows" else "Menlo", 10),
            bg="#090E17",
            fg="#E2E8F0",
            state="disabled"
        )
        self.log_area.pack(fill=tk.BOTH, expand=True)

    def clear_console(self):
        self.log_area.configure(state="normal")
        self.log_area.delete("1.0", tk.END)
        self.log_area.configure(state="disabled")

    def log(self, text):
        self.after(0, lambda: self._append_log(text))

    def _append_log(self, text):
        stamp = datetime.now().strftime("%H:%M:%S")
        self.log_area.configure(state="normal")
        self.log_area.insert(tk.END, f"[{stamp}] {text}\n")
        self.log_area.see(tk.END)
        self.log_area.configure(state="disabled")

    def run_in_thread(self, target_function, *args):
        # Non-blocking acquire prevents two workers from starting concurrently.
        if not self.worker_busy.acquire(blocking=False):
            self.log("[!] توجد عملية جارية بالفعل. انتظر انتهاءها أو اضغط إيقاف.")
            return
        self.stop_event.clear()
        # Mark lock as held by us; set_busy(True) must not re-acquire.
        self._worker_lock_held = True
        thread = threading.Thread(target=self._worker_wrapper, args=(target_function,) + args, daemon=True)
        thread.start()

    def _worker_wrapper(self, target_function, *args):
        self.set_busy(True)
        try:
            target_function(*args)
        except Exception as e:
            self.log(f"[!] خطأ غير متوقع: {e}")
        finally:
            if self.stop_event.is_set():
                self.log("[⏹] تم إيقاف العملية.")
            gc.collect()
            self.set_busy(False)

    # ---------------------------------------------------------------------
    # Undo Journal Persistence & UI
    # ---------------------------------------------------------------------
    def _load_undo_journal(self):
        try:
            if os.path.isfile(JOURNAL_FILE):
                with open(JOURNAL_FILE, "r", encoding="utf-8") as f:
                    data = json.load(f)
                    if isinstance(data, list):
                        return data[:20]
        except Exception:
            pass
        return []

    def _save_undo_journal(self):
        try:
            os.makedirs(JOURNAL_DIR, exist_ok=True)
            with open(JOURNAL_FILE, "w", encoding="utf-8") as f:
                json.dump(self.undo_batches[:20], f, ensure_ascii=False, indent=2)
        except Exception as e:
            self.log(f"[!] تعذر حفظ سجل التراجع: {e}")
        self.after(0, lambda: self.undo_btn.configure(text=f"↩️ سجل التراجع ({len(self.undo_batches)})"))

    def _record_undo_batch(self, operation_name, moves):
        if not moves:
            return
        batch = {
            "id": str(uuid.uuid4()),
            "timestamp": datetime.now().strftime("%Y-%m-%d %H:%M:%S"),
            "operation": operation_name,
            "moves": moves,  # list of {"src": original_path, "dst": moved_path}
        }
        self.undo_batches.insert(0, batch)
        self.undo_batches = self.undo_batches[:20]
        self._save_undo_journal()

    def open_undo_dialog(self):
        win = tk.Toplevel(self)
        win.title("سجل التراجع الفوري (Undo Journal)")
        win.geometry("640x420")
        win.transient(self)

        ttk.Label(
            win,
            text="اختر أي عملية نقل/فرز سابقة للتراجع الفوري وإرجاع الملفات إلى مساراتها الأصلية:",
            padding=10
        ).pack(anchor="e")

        listbox = tk.Listbox(win, font=("Arial", 10))
        listbox.pack(fill=tk.BOTH, expand=True, padx=12, pady=6)

        for b in self.undo_batches:
            listbox.insert(tk.END, f"[{b['timestamp']}] {b['operation']} — ({len(b['moves'])} ملف)")

        def do_undo():
            sel = listbox.curselection()
            if not sel:
                return
            idx = sel[0]
            batch = self.undo_batches[idx]
            win.destroy()
            self.run_in_thread(self._worker_undo_batch, batch)

        btns = ttk.Frame(win, padding=10)
        btns.pack(fill=tk.X)
        ttk.Button(btns, text="↩️ تراجع عن العملية المحددة", command=do_undo).pack(side=tk.LEFT)
        ttk.Button(btns, text="إغلاق", command=win.destroy).pack(side=tk.RIGHT)

    def _worker_undo_batch(self, batch):
        restored = 0
        for entry in reversed(batch["moves"]):
            if self.stop_event.is_set():
                break
            dst = safe_fs_path(entry["dst"])
            src = safe_fs_path(entry["src"])
            if os.path.exists(dst):
                try:
                    os.makedirs(os.path.dirname(src), exist_ok=True)
                    shutil.move(dst, src)
                    restored += 1
                except Exception as e:
                    self.log(f"[!] تعذر استعادة {os.path.basename(dst)}: {e}")
        self.log(f"[↩️] تم التراجع عن {batch['operation']}: استعادة {restored}/{len(batch['moves'])} ملف.")
        self.undo_batches = [b for b in self.undo_batches if b["id"] != batch["id"]]
        self._save_undo_journal()

    # ---------------------------------------------------------------------
    # Dry-Run Preview Modal (Blocking Safe Confirmation from Main Thread)
    # ---------------------------------------------------------------------
    def ask_dry_run_confirmation(self, title, summary, preview_lines):
        if not self.dry_run_var.get():
            return True
        decision = {"confirmed": False}
        done_event = threading.Event()

        def _show():
            dlg = tk.Toplevel(self)
            dlg.title(f"معاينة آمنة (Dry-Run): {title}")
            dlg.geometry("700x460")
            dlg.transient(self)
            dlg.grab_set()

            ttk.Label(dlg, text=summary, font=("Arial", 11, "bold"), foreground="#0F766E", padding=10).pack(anchor="e")

            txt = scrolledtext.ScrolledText(dlg, font=("Consolas", 9), height=16)
            txt.pack(fill=tk.BOTH, expand=True, padx=12, pady=4)
            for line in preview_lines[:500]:
                txt.insert(tk.END, line + "\n")
            if len(preview_lines) > 500:
                txt.insert(tk.END, f"\n... و {len(preview_lines) - 500} عنصر إضافي.\n")
            txt.configure(state="disabled")

            def confirm():
                decision["confirmed"] = True
                dlg.destroy()
                done_event.set()

            def cancel():
                decision["confirmed"] = False
                dlg.destroy()
                done_event.set()

            dlg.protocol("WM_DELETE_WINDOW", cancel)
            row = ttk.Frame(dlg, padding=10)
            row.pack(fill=tk.X)
            ttk.Button(row, text="✅ تأكيد وتنفيذ الآن", command=confirm).pack(side=tk.LEFT, padx=4)
            ttk.Button(row, text="❌ إلغاء", command=cancel).pack(side=tk.RIGHT, padx=4)

        self.after(0, _show)
        done_event.wait()
        return decision["confirmed"]

    # ---------------------------------------------------------------------
    # Shared File Scanning & Parallel Hashing Helpers
    # ---------------------------------------------------------------------
    SKIP_DIR_NAMES = {
        "_TidyBoxHub_Quarantine",
        "Legal_and_IDs",
        "Media_and_Scans",
        "General_Files",
        "Other_Files",
        ".git",
        ".Trash",
        "$RECYCLE.BIN",
        "System Volume Information",
        "__MACOSX",
    }
    SKIP_FILE_NAMES = {".DS_Store", "Thumbs.db", "desktop.ini", ".localized"}

    @staticmethod
    def iter_files(roots, recursive=True, skip_category_dirs=False):
        skip_dirs = FileCraftDesktopApp.SKIP_DIR_NAMES if skip_category_dirs else {
            "_TidyBoxHub_Quarantine", ".git", ".Trash", "$RECYCLE.BIN",
            "System Volume Information", "__MACOSX",
        }
        skip_files = FileCraftDesktopApp.SKIP_FILE_NAMES

        if not recursive:
            for root in roots:
                try:
                    with os.scandir(safe_fs_path(root)) as it:
                        for entry in it:
                            try:
                                if entry.is_file(follow_symlinks=False) and not entry.is_symlink():
                                    if entry.name in skip_files or entry.name.startswith("._"):
                                        continue
                                    yield entry.path
                            except OSError:
                                continue
                except OSError:
                    continue
            return
        stack = [safe_fs_path(r) for r in roots]
        while stack:
            current = stack.pop()
            try:
                with os.scandir(current) as it:
                    for entry in it:
                        try:
                            if entry.is_symlink():
                                continue
                            if entry.is_dir(follow_symlinks=False):
                                if entry.name in skip_dirs or entry.name.startswith("."):
                                    continue
                                stack.append(entry.path)
                            elif entry.is_file(follow_symlinks=False):
                                if entry.name in skip_files or entry.name.startswith("._"):
                                    continue
                                yield entry.path
                        except OSError:
                            continue
            except OSError:
                continue

    @staticmethod
    def partial_hash(path):
        try:
            hasher = hashlib.md5()
            p = safe_fs_path(path)
            with open(p, "rb") as f:
                hasher.update(f.read(8192))
            hasher.update(str(os.path.getsize(p)).encode())
            return hasher.hexdigest()
        except OSError:
            return None

    @staticmethod
    def full_hash(path):
        try:
            hasher = hashlib.blake2b(digest_size=32)
            p = safe_fs_path(path)
            with open(p, "rb") as f:
                while chunk := f.read(1048576):
                    hasher.update(chunk)
            return hasher.hexdigest()
        except OSError:
            return None

    def parallel_map(self, func, items, desc):
        """Run func over items in a thread pool; respects stop_event and returns [(item, result), ...]."""
        results = []
        if not items:
            return results
        workers = min(8, (os.cpu_count() or 4) + 2)
        done = 0
        total = len(items)
        with ThreadPoolExecutor(max_workers=workers) as pool:
            futures = {pool.submit(func, item): item for item in items}
            for future in as_completed(futures):
                if self.stop_event.is_set():
                    for f in futures:
                        f.cancel()
                    self.log("[⏹] أوقف المستخدم العملية أثناء المعالجة المتوازية.")
                    return None
                item = futures[future]
                try:
                    results.append((item, future.result()))
                except Exception:
                    results.append((item, None))
                done += 1
                if done % 200 == 0 or done == total:
                    self.log(f"[…] {desc}: {done}/{total}")
        return results

    def _delete_empty_dirs(self, target_dir, keep=()):
        deleted = 0
        keep_abs = {os.path.abspath(k) for k in keep}
        for root, _dirs, _files in os.walk(safe_fs_path(target_dir), topdown=False):
            if os.path.abspath(root) == os.path.abspath(target_dir):
                continue
            if self.stop_event.is_set():
                break
            try:
                if os.path.abspath(root) in keep_abs:
                    continue
                if not os.listdir(root):
                    os.rmdir(root)
                    deleted += 1
            except OSError:
                continue
        return deleted

    def _auto_empty_after(self, roots, var):
        if var.get() and not self.stop_event.is_set():
            removed = sum(self._delete_empty_dirs(r) for r in roots)
            if removed:
                self.log(f"[🧹] تم حذف {removed} مجلد فارغ بعد اكتمال العملية.")

    @staticmethod
    def compute_image_dhash(path):
        """Compute 64-bit Difference Hash (dHash) and dimensions using PyMuPDF Pixmap."""
        if not PYMUPDF_AVAILABLE:
            return None
        p = safe_fs_path(path)
        try:
            with fitz.open(p) as doc:
                pix = doc[0].get_pixmap(alpha=False)
                orig_w, orig_h = pix.width, pix.height
                if orig_w <= 0 or orig_h <= 0:
                    return None
                samples = pix.samples
                n = pix.n
                # Area-average downsample into 9x8 grayscale grid
                luma = []
                for gy in range(8):
                    y0 = int(gy * orig_h / 8)
                    y1 = max(y0 + 1, int((gy + 1) * orig_h / 8))
                    for gx in range(9):
                        x0 = int(gx * orig_w / 9)
                        x1 = max(x0 + 1, int((gx + 1) * orig_w / 9))
                        total = 0
                        cnt = 0
                        for py in range(y0, min(y1, orig_h)):
                            row_base = py * orig_w * n
                            for px in range(x0, min(x1, orig_w)):
                                idx = row_base + px * n
                                r = samples[idx]
                                g = samples[idx + 1] if n > 1 else r
                                b = samples[idx + 2] if n > 2 else r
                                total += (299 * r + 587 * g + 114 * b) // 1000
                                cnt += 1
                        luma.append(total // max(1, cnt))
                dhash = 0
                bit = 0
                for gy in range(8):
                    row_off = gy * 9
                    for gx in range(8):
                        if luma[row_off + gx] > luma[row_off + gx + 1]:
                            dhash |= (1 << bit)
                        bit += 1
                sz = os.path.getsize(p)
                return (dhash, orig_w, orig_h, sz)
        except Exception:
            return None

    @staticmethod
    def hamming_distance(h1, h2):
        return (h1 ^ h2).bit_count()

    def ask_similar_images_review(self, groups):
        """Show interactive group review dialog so user confirms which duplicate images to delete."""
        decision = {"selected": None}
        done_event = threading.Event()

        def _show():
            dlg = tk.Toplevel(self)
            dlg.title(f"مراجعة الصور المتطابقة ({len(groups)} مجموعة)")
            dlg.geometry("760x500")
            dlg.transient(self)
            dlg.grab_set()

            ttk.Label(
                dlg,
                text="يتم الاحتفاظ تلقائيًا بالصورة الأعلى دقة وحجمًا كأصل. راجع العناصر المحددة للحذف:",
                font=("Arial", 10, "bold"),
                foreground="#0F766E",
                padding=10
            ).pack(anchor="e")

            canvas = tk.Canvas(dlg, bg="#FFFFFF")
            scrollbar = ttk.Scrollbar(dlg, orient="vertical", command=canvas.yview)
            inner = ttk.Frame(canvas, padding=8)
            inner.bind("<Configure>", lambda _e: canvas.configure(scrollregion=canvas.bbox("all")))
            canvas.create_window((0, 0), window=inner, anchor="nw")
            canvas.configure(yscrollcommand=scrollbar.set)
            canvas.pack(side=tk.LEFT, fill=tk.BOTH, expand=True, padx=(12, 0), pady=4)
            scrollbar.pack(side=tk.RIGHT, fill=tk.Y, padx=(0, 12), pady=4)

            vars_list = []
            for g_idx, group in enumerate(groups, start=1):
                gf = ttk.LabelFrame(inner, text=f"مجموعة #{g_idx}", padding=6)
                gf.pack(fill=tk.X, expand=True, pady=4)
                for idx, item in enumerate(group):
                    var = tk.BooleanVar(value=(idx != 0))
                    vars_list.append((item["path"], var))
                    tag = "الأصل (احتفاظ)" if idx == 0 else f"تطابق {item['sim']}%"
                    kb = item["size"] / 1024.0
                    lbl = f"[{tag}] {os.path.basename(item['path'])} ({item['w']}x{item['h']} • {kb:.0f} KB) — {item['path']}"
                    ttk.Checkbutton(gf, text=lbl, variable=var).pack(anchor="w", pady=1)

            def confirm():
                decision["selected"] = [p for p, v in vars_list if v.get()]
                dlg.destroy()
                done_event.set()

            def cancel():
                decision["selected"] = None
                dlg.destroy()
                done_event.set()

            dlg.protocol("WM_DELETE_WINDOW", cancel)
            row = ttk.Frame(dlg, padding=10)
            row.pack(fill=tk.X)
            ttk.Button(row, text="🗑️ حذف الصور المحددة", command=confirm).pack(side=tk.LEFT, padx=4)
            ttk.Button(row, text="❌ إلغاء", command=cancel).pack(side=tk.RIGHT, padx=4)

        self.after(0, _show)
        done_event.wait()
        return decision["selected"]

    # =========================================================================
    # 1. Deduplication Tab
    # =========================================================================
    def setup_dedup_tab(self):
        mode_row = ttk.Frame(self.tab_dedup)
        mode_row.pack(fill=tk.X, pady=(0, 6))
        ttk.Label(mode_row, text="نوع الفحص:").pack(side=tk.RIGHT, padx=(8, 4))
        self.dedup_mode_var = tk.StringVar(value=DEDUP_MODES[0])
        ttk.Combobox(
            mode_row,
            textvariable=self.dedup_mode_var,
            state="readonly",
            values=list(DEDUP_MODES),
            width=34
        ).pack(side=tk.RIGHT, padx=4)

        ttk.Label(mode_row, text="عتبة التشابه البصري:").pack(side=tk.RIGHT, padx=(14, 4))
        self.dedup_threshold_var = tk.StringVar(value=list(SIMILARITY_THRESHOLDS.keys())[1])
        self.dedup_threshold_combo = ttk.Combobox(
            mode_row,
            textvariable=self.dedup_threshold_var,
            state="readonly",
            values=list(SIMILARITY_THRESHOLDS.keys()),
            width=28
        )
        self.dedup_threshold_combo.pack(side=tk.RIGHT, padx=4)

        ttk.Label(
            self.tab_dedup,
            text="فحص التطابق التام (الحجم -> بصمة 8KB -> BLAKE2b) أو فحص الصور المتطابقة والمتشابهة بصريًا عبر البصمة الإدراكية (dHash 64-bit).",
            wraplength=880
        ).pack(anchor="ne", pady=4)

        self.dedup_picker = MultiFolderPicker(self.tab_dedup, "المجلدات المطلوب فحصها معًا", self.log)
        self.dedup_picker.pack(fill=tk.BOTH, expand=True, pady=8)

        opts = ttk.Frame(self.tab_dedup)
        opts.pack(fill=tk.X, pady=4)
        self.dedup_recursive_var = tk.BooleanVar(value=True)
        ttk.Checkbutton(opts, text="تضمين المجلدات الفرعية (فحص كل المحتويات المتداخلة)", variable=self.dedup_recursive_var).pack(anchor="ne")
        self.dedup_auto_empty_var = tk.BooleanVar(value=True)
        ttk.Checkbutton(opts, text="حذف المجلدات الفارغة تلقائيًا بعد إزالة المكررات", variable=self.dedup_auto_empty_var).pack(anchor="ne")
        self.dedup_stop_empty_var = tk.BooleanVar(value=False)
        ttk.Checkbutton(opts, text="عند الضغط على إيقاف: احذف المجلدات الفارغة الناتجة", variable=self.dedup_stop_empty_var).pack(anchor="ne")
        self.dedup_quarantine_var = tk.BooleanVar(value=True)
        ttk.Checkbutton(
            opts,
            text="نقل المكررات إلى مجلد _TidyBoxHub_Quarantine بدل الحذف النهائي (آمن + قابل للتراجع)",
            variable=self.dedup_quarantine_var,
        ).pack(anchor="ne")

        ttk.Button(
            self.tab_dedup,
            text="🚀 بدء فحص وحذف المكررات",
            style="Accent.TButton",
            command=lambda: self.run_in_thread(self.worker_dedup)
        ).pack(anchor="e", pady=10)


    def _remove_or_quarantine(self, path, roots):
        """Move duplicate to quarantine under first root, or delete permanently."""
        if self.dedup_quarantine_var.get() and roots:
            qdir = os.path.join(roots[0], "_TidyBoxHub_Quarantine")
            os.makedirs(safe_fs_path(qdir), exist_ok=True)
            base = os.path.basename(path)
            dest = os.path.join(qdir, base)
            if os.path.exists(safe_fs_path(dest)):
                stem, ext = os.path.splitext(base)
                dest = os.path.join(qdir, f"{stem}_{uuid.uuid4().hex[:8]}{ext}")
            shutil.move(safe_fs_path(path), safe_fs_path(dest))
            return ("quarantine", dest)
        os.remove(safe_fs_path(path))
        return ("delete", path)

    def worker_dedup(self):
        roots = [r for r in self.dedup_picker.get_folders() if os.path.isdir(r)]
        if not roots:
            self.log("[-] يرجى إضافة مجلد واحد صالح على الأقل.")
            return

        self.cleanup_empty_after_stop = self.dedup_stop_empty_var.get()
        self.active_roots = roots

        if self.dedup_mode_var.get() == DEDUP_MODES[1]:
            self._worker_similar_images_dedup(roots)
            return

        self.log(f"[+] بدء فحص التكرارات عبر {len(roots)} مجلد...")

        size_map = defaultdict(list)
        count = 0
        for p in self.iter_files(roots, recursive=self.dedup_recursive_var.get()):
            if self.stop_event.is_set():
                return
            try:
                sz = os.path.getsize(p)
                if sz > 0:
                    size_map[sz].append(p)
            except OSError:
                continue
            count += 1
        self.log(f"[✓] تم مسح {count} ملف.")

        candidates = [p for paths in size_map.values() if len(paths) > 1 for p in paths]
        if not candidates:
            self.log("[✓] لا توجد أي ملفات مكررة.")
            return

        sample_results = self.parallel_map(self.partial_hash, candidates, "بصمة سريعة")
        if sample_results is None:
            return
        sample_map = defaultdict(list)
        for p, h in sample_results:
            if h:
                sample_map[h].append(p)
        full_candidates = [p for paths in sample_map.values() if len(paths) > 1 for p in paths]
        if not full_candidates:
            self.log("[✓] لا توجد مكررات حقيقية.")
            return

        full_results = self.parallel_map(self.full_hash, full_candidates, "بصمة كاملة BLAKE2b")
        if full_results is None:
            return
        full_map = defaultdict(list)
        for p, h in full_results:
            if h:
                full_map[h].append(p)

        to_delete = []
        reclaim_bytes = 0
        for _h, paths in full_map.items():
            if len(paths) > 1:
                paths.sort(key=lambda x: (len(x), x))
                for dup in paths[1:]:
                    to_delete.append(dup)
                    try:
                        reclaim_bytes += os.path.getsize(dup)
                    except OSError:
                        pass

        if not to_delete:
            self.log("[✓] لا توجد مكررات مطابقة في المحتوى.")
            return

        mb = reclaim_bytes / (1024 * 1024)
        use_q = self.dedup_quarantine_var.get()
        action_label = "QUARANTINE" if use_q else "DELETE"
        preview_lines = [f"{action_label}: {p}" for p in to_delete]
        title = "حجر التكرارات" if use_q else "حذف التكرارات"
        summary = (
            f"سيتم نقل {len(to_delete)} ملف مكرر إلى مجلد الحجر وتوفير {mb:.2f} ميجابايت."
            if use_q else
            f"سيتم حذف {len(to_delete)} ملف مكرر نهائياً وتوفير {mb:.2f} ميجابايت."
        )
        if not self.ask_dry_run_confirmation(title, summary, preview_lines):
            self.log("[⏹] ألغى المستخدم التنفيذ بعد المعاينة.")
            return

        deleted = 0
        undo_moves = []
        for dup in to_delete:
            if self.stop_event.is_set():
                break
            try:
                action, dest = self._remove_or_quarantine(dup, roots)
                deleted += 1
                if action == "quarantine":
                    undo_moves.append({"src": dup, "dst": dest})
                    self.log(f"[📦] نُقل المكرر إلى الحجر: {os.path.basename(dup)}")
                else:
                    self.log(f"[-] تم حذف المكرر: {os.path.basename(dup)}")
            except OSError as e:
                self.log(f"[!] خطأ أثناء معالجة {dup}: {e}")

        if undo_moves:
            self._record_undo_batch("حجر المكررات", undo_moves)
        mode_txt = "حجر" if self.dedup_quarantine_var.get() else "حذف"
        self.log(f"[🎉] اكتملت إزالة التكرارات ({mode_txt}): {deleted} ملف وتوفير {mb:.2f} MB.")
        self._auto_empty_after(roots, self.dedup_auto_empty_var)

    def _worker_similar_images_dedup(self, roots):
        if not PYMUPDF_AVAILABLE:
            self.log("[-] مكتبة PyMuPDF مطلوبة لفحص الصور: pip install pymupdf")
            return
        max_dist = SIMILARITY_THRESHOLDS.get(self.dedup_threshold_var.get(), 3)
        self.log(f"[🖼️] بدء فحص الصور المتطابقة بصريًا عبر {len(roots)} مجلد...")
        images = [
            p for p in self.iter_files(roots, recursive=self.dedup_recursive_var.get())
            if os.path.splitext(p)[1].lower() in IMAGE_EXTS and os.path.getsize(p) > 0
        ]
        if len(images) < 2:
            self.log(f"[✓] تم العثور على {len(images)} صورة فقط — لا توجد صور كافية للمقارنة.")
            return

        hashed = self.parallel_map(self.compute_image_dhash, images, "بصمة إدراكية dHash")
        if hashed is None:
            return
        samples = [
            {"path": p, "dhash": res[0], "w": res[1], "h": res[2], "size": res[3]}
            for p, res in hashed if res is not None
        ]
        samples.sort(key=lambda s: (-(s["w"] * s["h"]), -s["size"], len(s["path"]), s["path"]))
        assigned = [False] * len(samples)
        groups = []
        for i, anchor in enumerate(samples):
            if assigned[i]:
                continue
            members = []
            for j in range(i, len(samples)):
                if assigned[j]:
                    continue
                dist = self.hamming_distance(anchor["dhash"], samples[j]["dhash"])
                if dist <= max_dist:
                    assigned[j] = True
                    sim_pct = round(((64 - dist) / 64.0) * 100)
                    members.append({**samples[j], "sim": sim_pct})
            if len(members) > 1:
                groups.append(members)
            else:
                assigned[i] = True

        if not groups:
            self.log("[✓] لم يتم العثور على صور متشابهة عند العتبة المحددة.")
            return

        selected = self.ask_similar_images_review(groups)
        if not selected:
            self.log("[⏹] لم يتم تحديد أي صور للحذف.")
            return

        reclaim_bytes = sum(os.path.getsize(p) for p in selected if os.path.exists(p))
        mb = reclaim_bytes / (1024 * 1024)
        if not self.ask_dry_run_confirmation(
            "حذف الصور المتطابقة",
            f"سيتم حذف {len(selected)} صورة متشابهة وتوفير {mb:.2f} ميجابايت.",
            [f"DELETE: {p}" for p in selected]
        ):
            return

        deleted = 0
        undo_moves = []
        for dup in selected:
            if self.stop_event.is_set():
                break
            try:
                action, dest = self._remove_or_quarantine(dup, roots)
                deleted += 1
                if action == "quarantine":
                    undo_moves.append({"src": dup, "dst": dest})
                    self.log(f"[📦] نُقلت صورة متشابهة إلى الحجر: {os.path.basename(dup)}")
                else:
                    self.log(f"[-] تم حذف الصورة المتشابهة: {os.path.basename(dup)}")
            except OSError as e:
                self.log(f"[!] تعذر معالجة {dup}: {e}")

        if undo_moves:
            self._record_undo_batch("حجر الصور المتشابهة", undo_moves)
        mode_txt = "حجر" if self.dedup_quarantine_var.get() else "حذف"
        self.log(f"[🎉] اكتمل فحص الصور ({mode_txt}): {deleted} صورة وتوفير {mb:.2f} MB.")
        self._auto_empty_after(roots, self.dedup_auto_empty_var)

    # =========================================================================
    # 2. Smart Categorization Tab
    # =========================================================================
    def setup_sort_tab(self):
        ttk.Label(
            self.tab_sort,
            text="تصنيف الملفات تلقائيًا إلى: Legal_and_IDs، Media_and_Scans، و General_Files.",
            wraplength=880
        ).pack(anchor="ne", pady=5)

        self.sort_picker = MultiFolderPicker(self.tab_sort, "المجلدات المطلوب فرزها معًا", self.log)
        self.sort_picker.pack(fill=tk.BOTH, expand=True, pady=8)

        opts = ttk.Frame(self.tab_sort)
        opts.pack(fill=tk.X, pady=4)
        self.sort_recursive_var = tk.BooleanVar(value=True)
        ttk.Checkbutton(opts, text="تضمين المجلدات الفرعية", variable=self.sort_recursive_var).pack(anchor="ne")
        self.sort_auto_empty_var = tk.BooleanVar(value=True)
        ttk.Checkbutton(opts, text="حذف المجلدات الفارغة تلقائيًا بعد الفرز", variable=self.sort_auto_empty_var).pack(anchor="ne")

        ttk.Button(
            self.tab_sort,
            text="🚀 بدء الفرز والتصنيف الذكي",
            style="Accent.TButton",
            command=lambda: self.run_in_thread(self.worker_sort)
        ).pack(anchor="e", pady=10)

    def worker_sort(self):
        roots = [r for r in self.sort_picker.get_folders() if os.path.isdir(r)]
        if not roots:
            self.log("[-] يرجى إضافة مجلد واحد صالح على الأقل.")
            return
        self.active_roots = roots
        recursive = self.sort_recursive_var.get()
        planned = []

        for target_dir in roots:
            dir_legal = os.path.join(target_dir, "Legal_and_IDs")
            dir_media = os.path.join(target_dir, "Media_and_Scans")
            dir_general = os.path.join(target_dir, "General_Files")

            # skip_category_dirs=True avoids re-sorting files already classified
            entries = list(self.iter_files([target_dir], recursive=recursive, skip_category_dirs=True))
            for src in entries:
                item = os.path.basename(src)
                _, ext = os.path.splitext(item.lower())
                name_lower = item.lower()
                if any(k in name_lower for k in LEGAL_KEYWORDS):
                    dest_dir = dir_legal
                elif ext in MEDIA_EXTS or "scan" in name_lower or "صورة" in name_lower:
                    dest_dir = dir_media
                else:
                    dest_dir = dir_general
                # Skip if already in the destination folder
                if os.path.dirname(src) == dest_dir:
                    continue
                planned.append((target_dir, src, dest_dir))

        if not planned:
            self.log("[✓] لا توجد ملفات للفرز.")
            return

        preview = [f"{os.path.basename(src)}  ->  {os.path.basename(dst_dir)}/" for _, src, dst_dir in planned]
        if not self.ask_dry_run_confirmation("الفرز الذكي", f"سيتم فرز ونقل {len(planned)} ملف.", preview):
            self.log("[⏹] ألغى المستخدم الفرز بعد المعاينة.")
            return

        undo_moves = []
        keep_dirs = set()
        for target_dir, src, dest_dir in planned:
            if self.stop_event.is_set():
                break
            os.makedirs(dest_dir, exist_ok=True)
            keep_dirs.add(dest_dir)
            item = os.path.basename(src)
            dest = os.path.join(dest_dir, item)
            if os.path.exists(dest):
                base, ext2 = os.path.splitext(item)
                dest = os.path.join(dest_dir, f"{base}_{hashlib.md5(src.encode()).hexdigest()[:6]}{ext2}")
            try:
                shutil.move(safe_fs_path(src), safe_fs_path(dest))
                undo_moves.append({"src": src, "dst": dest})
            except Exception as e:
                self.log(f"[!] خطأ في نقل {item}: {e}")

        self._record_undo_batch("الفرز الذكي", undo_moves)
        self.log(f"[✓] تم فرز {len(undo_moves)} ملف بنجاح.")

        if self.sort_auto_empty_var.get() and not self.stop_event.is_set():
            removed = sum(self._delete_empty_dirs(r, keep=keep_dirs) for r in roots)
            if removed:
                self.log(f"[🧹] تم حذف {removed} مجلد فارغ.")

    # =========================================================================
    # 3. PDF Tab
    # =========================================================================
    def setup_pdf_tab(self):
        ttk.Label(
            self.tab_pdf,
            text="اختر ملف PDF واحدًا أو أكثر مباشرة لاستخراج النصوص أو الدمج، أو أضف مجلدات كاملة لمعالجة كل مجلد فرعي.",
            wraplength=880
        ).pack(anchor="ne", pady=5)

        self.pdf_file_picker = MultiPdfFilePicker(self.tab_pdf, "ملفات PDF فردية (ملف واحد أو أكثر)", self.log)
        self.pdf_file_picker.pack(fill=tk.X, pady=4)

        self.pdf_picker = MultiFolderPicker(self.tab_pdf, "المجلدات المطلوب معالجتها معًا (اختياري)", self.log)
        self.pdf_picker.pack(fill=tk.BOTH, expand=True, pady=6)

        opts = ttk.Frame(self.tab_pdf)
        opts.pack(fill=tk.X, pady=4)
        self.pdf_recursive_var = tk.BooleanVar(value=True)
        ttk.Checkbutton(opts, text="تضمين المجلدات الفرعية", variable=self.pdf_recursive_var).pack(anchor="ne")
        self.pdf_auto_empty_var = tk.BooleanVar(value=True)
        ttk.Checkbutton(opts, text="حذف المجلدات الفارغة تلقائيًا بعد المعالجة", variable=self.pdf_auto_empty_var).pack(anchor="ne")

        actions = ttk.Frame(self.tab_pdf)
        actions.pack(anchor="e", pady=10)
        ttk.Button(actions, text="دمج ملفات PDF المحددة / كل مجلد فرعي", command=lambda: self.run_in_thread(self.worker_pdf_merge)).pack(side=tk.LEFT, padx=6)
        ttk.Button(actions, text="استخراج النصوص السريع إلى ملفات TXT", command=lambda: self.run_in_thread(self.worker_pdf_to_txt)).pack(side=tk.LEFT, padx=6)

    def _pdf_inputs(self):
        roots = [r for r in self.pdf_picker.get_folders() if os.path.isdir(r)]
        picked_files = [f for f in self.pdf_file_picker.get_files() if os.path.isfile(f)]
        if not roots and not picked_files:
            self.log("[-] يرجى إضافة ملف PDF واحد أو مجلد واحد صالح على الأقل.")
            return [], []
        self.active_roots = roots
        if not PYMUPDF_AVAILABLE:
            self.log("[-] مكتبة PyMuPDF غير مثبتة. يرجى تثبيتها عبر: pip install pymupdf")
            return [], []
        return roots, picked_files

    def worker_pdf_merge(self):
        roots, picked_files = self._pdf_inputs()
        if not roots and not picked_files:
            return
        groups = []
        for target_dir in roots:
            for root, dirs, files in os.walk(target_dir):
                if not self.pdf_recursive_var.get() and root != target_dir:
                    dirs[:] = []
                    continue
                pdfs = sorted(f for f in files if f.lower().endswith(".pdf") and not f.endswith("_مدمج.pdf"))
                if len(pdfs) > 1:
                    groups.append((root, pdfs))

        has_picked_merge = len(picked_files) >= 2
        if not groups and not has_picked_merge:
            self.log("[✓] يرجى تحديد ملفَي PDF على الأقل أو مجلد يحتوي على أكثر من ملف PDF للدمج.")
            return

        preview = [f"{os.path.basename(r)}_مدمج.pdf  <-  ({len(fs)} ملفات)" for r, fs in groups]
        if has_picked_merge:
            preview.append(f"TidyBoxHub_مدمج.pdf  <-  ({len(picked_files)} ملفات فردية محددة)")
        if not self.ask_dry_run_confirmation("دمج PDF", f"سيتم إنشاء {len(preview)} ملف PDF مدمج.", preview):
            return

        merged_count = 0
        for root, pdf_files in groups:
            if self.stop_event.is_set():
                break
            folder_name = os.path.basename(root)
            merged_output = safe_fs_path(os.path.join(root, f"{folder_name}_مدمج.pdf"))
            doc_merged = fitz.open()
            try:
                inserted = 0
                for pdf in pdf_files:
                    try:
                        with fitz.open(safe_fs_path(os.path.join(root, pdf))) as d:
                            doc_merged.insert_pdf(d)
                            inserted += 1
                    except Exception as e:
                        self.log(f"[!] خطأ في ضم {pdf}: {e}")
                if inserted == 0:
                    self.log(f"[!] تخطي الدمج في {folder_name}: لم يُضم أي ملف صالح.")
                    continue
                doc_merged.save(merged_output)
                merged_count += 1
                self.log(f"[✓] تم إنشاء ملف مدمج: {os.path.basename(merged_output)}")
            finally:
                doc_merged.close()

        if has_picked_merge and not self.stop_event.is_set():
            out_dir = os.path.dirname(picked_files[0])
            merged_output = safe_fs_path(os.path.join(out_dir, "TidyBoxHub_مدمج.pdf"))
            doc_merged = fitz.open()
            try:
                inserted = 0
                for pdf_path in picked_files:
                    try:
                        with fitz.open(safe_fs_path(pdf_path)) as d:
                            doc_merged.insert_pdf(d)
                            inserted += 1
                    except Exception as e:
                        self.log(f"[!] خطأ في ضم {os.path.basename(pdf_path)}: {e}")
                if inserted == 0:
                    self.log("[!] تخطي دمج الملفات المحددة: لم يُضم أي ملف صالح.")
                else:
                    doc_merged.save(merged_output)
                    merged_count += 1
                    self.log(f"[✓] تم إنشاء ملف مدمج للملفات المحددة: {merged_output}")
            finally:
                doc_merged.close()

        self.log(f"[🎉] اكتمل دمج ملفات PDF: {merged_count} ملف مجمع.")
        self._auto_empty_after(roots, self.pdf_auto_empty_var)

    def worker_pdf_to_txt(self):
        roots, picked_files = self._pdf_inputs()
        if not roots and not picked_files:
            return
        folder_pdfs = [p for p in self.iter_files(roots, recursive=self.pdf_recursive_var.get()) if p.lower().endswith(".pdf")] if roots else []
        pdfs = list(dict.fromkeys(picked_files + folder_pdfs))
        if not pdfs:
            self.log("[✓] لم يتم العثور على ملفات PDF.")
            return
        preview = [f"{os.path.splitext(os.path.basename(p))[0]}.txt" for p in pdfs]
        if not self.ask_dry_run_confirmation("استخراج نصوص PDF", f"سيتم استخراج النصوص من {len(pdfs)} ملف PDF.", preview):
            return

        converted = 0
        for pdf_path in pdfs:
            if self.stop_event.is_set():
                break
            txt_path = os.path.splitext(pdf_path)[0] + ".txt"
            try:
                with fitz.open(pdf_path) as doc:
                    text = "\n".join(page.get_text() for page in doc)
                with open(txt_path, "w", encoding="utf-8") as out:
                    out.write(text)
                converted += 1
                self.log(f"[✓] تم استخراج النص: {os.path.basename(txt_path)}")
            except Exception as e:
                self.log(f"[!] تعذر تحويل {os.path.basename(pdf_path)}: {e}")

        self.log(f"[✓] اكتمل استخراج النصوص: تم تحويل {converted} ملف PDF إلى TXT.")
        if roots:
            self._auto_empty_after(roots, self.pdf_auto_empty_var)

    # =========================================================================
    # 4. Cleanup & Flattening Tab
    # =========================================================================
    def setup_cleanup_tab(self):
        ttk.Label(
            self.tab_cleanup,
            text="سحب كافة الملفات المتشعبة إلى المجلد الرئيسي (تسطيح)، أو حذف المجلدات الفارغة المتداخلة.",
            wraplength=880
        ).pack(anchor="ne", pady=5)

        self.cleanup_picker = MultiFolderPicker(self.tab_cleanup, "المجلدات المطلوب تنظيفها معًا", self.log)
        self.cleanup_picker.pack(fill=tk.BOTH, expand=True, pady=8)

        self.cleanup_auto_empty_var = tk.BooleanVar(value=True)
        ttk.Checkbutton(self.tab_cleanup, text="حذف المجلدات الفارغة تلقائيًا بعد التسطيح", variable=self.cleanup_auto_empty_var).pack(anchor="ne", pady=4)

        actions = ttk.Frame(self.tab_cleanup)
        actions.pack(anchor="e", pady=10)
        ttk.Button(actions, text="تسطيح المجلدات (سحب كل الملفات للخارج)", command=lambda: self.run_in_thread(self.worker_flatten)).pack(side=tk.LEFT, padx=6)
        ttk.Button(actions, text="حذف المجلدات الفرعية الفارغة", command=lambda: self.run_in_thread(self.worker_clean_empty)).pack(side=tk.LEFT, padx=6)

    def worker_flatten(self):
        roots = [r for r in self.cleanup_picker.get_folders() if os.path.isdir(r)]
        if not roots:
            self.log("[-] يرجى إضافة مجلد واحد صالح على الأقل.")
            return
        self.active_roots = roots
        planned = []
        skip_dirs = self.SKIP_DIR_NAMES
        skip_files = self.SKIP_FILE_NAMES
        for target_dir in roots:
            for root, dirs, files in os.walk(target_dir, topdown=True):
                # Don't descend into quarantine / system folders
                dirs[:] = [d for d in dirs if d not in skip_dirs and not d.startswith(".")]
                if os.path.abspath(root) == os.path.abspath(target_dir):
                    continue
                for file in files:
                    if file in skip_files or file.startswith("._"):
                        continue
                    planned.append((target_dir, os.path.join(root, file)))

        if not planned:
            self.log("[✓] لا توجد ملفات متداخلة للتسطيح.")
            return

        preview = [f"{src}  ->  {target_dir}/" for target_dir, src in planned]
        if not self.ask_dry_run_confirmation("تسطيح المجلدات", f"سيتم سحب {len(planned)} ملف إلى المجلدات الرئيسية.", preview):
            return

        undo_moves = []
        for target_dir, src in planned:
            if self.stop_event.is_set():
                break
            file = os.path.basename(src)
            dest = os.path.join(target_dir, file)
            if os.path.exists(dest):
                base, ext = os.path.splitext(file)
                dest = os.path.join(target_dir, f"{base}_{hashlib.md5(src.encode()).hexdigest()[:6]}{ext}")
            try:
                shutil.move(safe_fs_path(src), safe_fs_path(dest))
                undo_moves.append({"src": src, "dst": dest})
            except Exception as e:
                self.log(f"[!] خطأ في نقل {file}: {e}")

        self._record_undo_batch("تسطيح المجلدات", undo_moves)
        self.log(f"[✓] تم تسطيح ونقل {len(undo_moves)} ملف بنجاح.")
        self._auto_empty_after(roots, self.cleanup_auto_empty_var)

    def worker_clean_empty(self):
        roots = [r for r in self.cleanup_picker.get_folders() if os.path.isdir(r)]
        if not roots:
            self.log("[-] يرجى إضافة مجلد واحد صالح على الأقل.")
            return
        total = sum(self._delete_empty_dirs(r) for r in roots)
        self.log(f"[✓] تم حذف {total} مجلد فارغ في المجموع.")

    # =========================================================================
    # 5. Custom Rules Tab
    # =========================================================================
    def setup_rules_tab(self):
        ttk.Label(
            self.tab_rules,
            text="أنشئ قواعد للفرز: كلمات مفتاحية في الاسم، امتدادات، أو أجزاء من المسار. تُطبَّق بالترتيب من الأعلى للأسفل.",
            wraplength=880
        ).pack(anchor="ne", pady=(4, 2))

        self.rules_picker = MultiFolderPicker(self.tab_rules, "المجلدات المطلوب فرزها معًا", self.log)
        self.rules_picker.pack(fill=tk.X, pady=4)

        rules_frame = ttk.LabelFrame(self.tab_rules, text="قواعد الفرز (بترتيب الأولوية)", padding=6)
        rules_frame.pack(fill=tk.BOTH, expand=True, pady=4)

        columns = ("rtype", "value", "target")
        self.rules_tree = ttk.Treeview(rules_frame, columns=columns, show="headings", height=5)
        self.rules_tree.heading("rtype", text="نوع القاعدة")
        self.rules_tree.heading("value", text="القيم (مفصولة بفواصل)")
        self.rules_tree.heading("target", text="مجلد الهدف")
        self.rules_tree.column("rtype", width=150, anchor="center")
        self.rules_tree.column("value", width=300)
        self.rules_tree.column("target", width=160)

        tree_side = ttk.Frame(rules_frame)
        tree_side.pack(side=tk.RIGHT, fill=tk.BOTH, expand=True, padx=(6, 0))
        self.rules_tree.pack(in_=tree_side, side=tk.TOP, fill=tk.BOTH, expand=True)

        toolbar = ttk.Frame(tree_side)
        toolbar.pack(side=tk.BOTTOM, fill=tk.X, pady=(4, 0))
        ttk.Button(toolbar, text="⬆️", width=3, command=lambda: self._move_rule(-1)).pack(side=tk.RIGHT, padx=1)
        ttk.Button(toolbar, text="⬇️", width=3, command=lambda: self._move_rule(1)).pack(side=tk.RIGHT, padx=1)
        ttk.Button(toolbar, text="🧹 تفريغ الكل", command=lambda: self.rules_tree.delete(*self.rules_tree.get_children())).pack(side=tk.LEFT, padx=2)
        ttk.Button(toolbar, text="💾 حفظ (JSON)", command=self.save_rules_json).pack(side=tk.LEFT, padx=2)
        ttk.Button(toolbar, text="📂 استيراد (JSON)", command=self.load_rules_json).pack(side=tk.LEFT, padx=2)

        editor = ttk.Frame(rules_frame)
        editor.pack(side=tk.LEFT, fill=tk.Y, padx=(0, 8))

        self.rule_type_var = tk.StringVar(value=RULE_TYPES[0])
        ttk.Label(editor, text="نوع القاعدة:").pack(anchor="e")
        ttk.Combobox(editor, textvariable=self.rule_type_var, state="readonly", values=list(RULE_TYPES)).pack(fill=tk.X, pady=(0, 4))

        ttk.Label(editor, text="القيم (مفصولة بفواصل):").pack(anchor="e")
        self.rule_value_var = tk.StringVar()
        ttk.Entry(editor, textvariable=self.rule_value_var).pack(fill=tk.X, pady=(0, 2))
        self.rule_value_hint = ttk.Label(editor, text="مثال: عقد، هوية، حكم", foreground="#555")
        self.rule_value_hint.pack(anchor="e", pady=(0, 4))
        self.rule_type_var.trace_add("write", self._update_rule_value_hint)

        ttk.Label(editor, text="مجلد الهدف:").pack(anchor="e")
        self.rule_target_var = tk.StringVar()
        ttk.Entry(editor, textvariable=self.rule_target_var).pack(fill=tk.X, pady=(0, 6))

        add_row = ttk.Frame(editor)
        add_row.pack(fill=tk.X)
        ttk.Button(add_row, text="➕ إضافة قاعدة", command=self.add_rule).pack(side=tk.RIGHT, padx=(0, 2))
        ttk.Button(add_row, text="🗑️ حذف المحددة", command=self.remove_selected_rule).pack(side=tk.LEFT, padx=(2, 0))

        opts = ttk.Frame(self.tab_rules)
        opts.pack(fill=tk.X, pady=(4, 0))
        ttk.Button(opts, text="🚀 بدء الفرز حسب القواعد المخصصة", style="Accent.TButton", command=lambda: self.run_in_thread(self.worker_rules_sort)).pack(side=tk.LEFT, padx=4, pady=4)

        self.rules_recursive_var = tk.BooleanVar(value=True)
        ttk.Checkbutton(opts, text="تضمين المجلدات الفرعية", variable=self.rules_recursive_var).pack(side=tk.RIGHT, padx=6)
        self.rules_auto_empty_var = tk.BooleanVar(value=True)
        ttk.Checkbutton(opts, text="حذف المجلدات الفارغة بعد الفرز", variable=self.rules_auto_empty_var).pack(side=tk.RIGHT, padx=6)

        self.rules_unmatched_var = tk.StringVar(value=UNMATCHED_KEEP)
        ttk.Combobox(opts, textvariable=self.rules_unmatched_var, state="readonly", values=[UNMATCHED_KEEP, UNMATCHED_OTHER], width=36).pack(side=tk.RIGHT, padx=4)

    def _update_rule_value_hint(self, *_args):
        rtype = self.rule_type_var.get()
        hints = {
            "كلمات مفتاحية في الاسم": "مثال: عقد، هوية، حكم",
            "امتدادات الملفات": "مثال: pdf, docx, jpg",
            "جزء من المسار": "مثال: Downloads/2024, قسم الشؤون القانونية",
        }
        self.rule_value_hint.configure(text=hints.get(rtype, ""))

    def add_rule(self):
        rtype = self.rule_type_var.get()
        raw_value = self.rule_value_var.get().strip()
        target = self.rule_target_var.get().strip()
        if not raw_value or not target:
            messagebox.showwarning("تنبيه", "يرجى إدخال قيم القاعدة ومجلد الهدف.")
            return
        self.rules_tree.insert("", tk.END, values=(rtype, raw_value, target))
        self.rule_value_var.set("")
        self.rule_target_var.set("")
        self.log(f"[+] تمت إضافة قاعدة: {rtype} -> {target}")

    def remove_selected_rule(self):
        for item in self.rules_tree.selection():
            self.rules_tree.delete(item)

    def _move_rule(self, offset):
        selection = self.rules_tree.selection()
        if not selection:
            return
        item = selection[0]
        idx = self.rules_tree.index(item)
        new_idx = idx + offset
        if 0 <= new_idx < len(self.rules_tree.get_children()):
            self.rules_tree.move(item, "", new_idx)

    def _collect_rules(self):
        rules = []
        for item in self.rules_tree.get_children():
            rtype, raw_value, target = self.rules_tree.item(item, "values")
            if str(rtype).strip() in RULE_TYPES and str(raw_value).strip() and str(target).strip():
                rules.append((str(rtype).strip(), str(raw_value).strip(), str(target).strip()))
        return rules

    @staticmethod
    def _compile_rule(rtype, raw_value):
        tokens = [t.strip() for t in raw_value.replace("،", ",").split(",") if t.strip()]
        if rtype == "امتدادات الملفات":
            return {t.lower() if t.startswith(".") else "." + t.lower() for t in tokens}
        if rtype == "جزء من المسار":
            return [t.lower().replace("\\", "/") for t in tokens]
        return [t.lower() for t in tokens]

    @staticmethod
    def _rule_matches(rtype, compiled, src):
        if rtype == "امتدادات الملفات":
            return os.path.splitext(src)[1].lower() in compiled
        if rtype == "جزء من المسار":
            norm = src.replace("\\", "/").lower()
            return any(frag in norm for frag in compiled)
        return any(k in os.path.basename(src).lower() for k in compiled)

    def save_rules_json(self):
        rules = self._collect_rules()
        if not rules:
            messagebox.showwarning("تنبيه", "لا توجد قواعد لحفظها.")
            return
        path = filedialog.asksaveasfilename(title="حفظ القواعد", defaultextension=".json", filetypes=[("JSON", "*.json")])
        if not path:
            return
        data = [{"type": rt, "value": rv, "target": tg} for rt, rv, tg in rules]
        with open(path, "w", encoding="utf-8") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
        self.log(f"[✓] تم حفظ {len(rules)} قاعدة في: {path}")

    def load_rules_json(self):
        path = filedialog.askopenfilename(title="استيراد القواعد", filetypes=[("JSON", "*.json")])
        if not path:
            return
        with open(path, "r", encoding="utf-8") as f:
            data = json.load(f)
        imported = 0
        for entry in data if isinstance(data, list) else []:
            rt = str(entry.get("type", "")).strip()
            rv = str(entry.get("value", "")).strip()
            tg = str(entry.get("target", "")).strip()
            if rt in RULE_TYPES and rv and tg:
                self.rules_tree.insert("", tk.END, values=(rt, rv, tg))
                imported += 1
        self.log(f"[✓] تم استيراد {imported} قاعدة من: {path}")

    def worker_rules_sort(self):
        roots = [r for r in self.rules_picker.get_folders() if os.path.isdir(r)]
        if not roots:
            self.log("[-] يرجى إضافة مجلد واحد صالح على الأقل.")
            return
        raw_rules = self._collect_rules()
        if not raw_rules:
            self.log("[-] لا توجد قواعد. أضف قاعدة واحدة على الأقل.")
            return

        rules = [(rt, self._compile_rule(rt, rv), tg) for rt, rv, tg in raw_rules]
        recursive = self.rules_recursive_var.get()
        move_unmatched = self.rules_unmatched_var.get() == UNMATCHED_OTHER
        planned = []
        keep_names = {tg for _, _, tg in raw_rules}
        if move_unmatched:
            keep_names.add("Other_Files")

        for target_dir in roots:
            entries = list(self.iter_files([target_dir], recursive=recursive))
            for src in entries:
                rel = os.path.relpath(src, target_dir)
                top = rel.split(os.sep)[0]
                if os.sep in rel and top in keep_names:
                    continue
                dest_name = None
                for rt, comp, tg in rules:
                    if self._rule_matches(rt, comp, src):
                        dest_name = tg
                        break
                if dest_name is None and move_unmatched:
                    dest_name = "Other_Files"
                if dest_name:
                    planned.append((target_dir, src, os.path.normpath(os.path.join(target_dir, dest_name))))

        if not planned:
            self.log("[✓] لم تطابق أي ملفات القواعد المحددة.")
            return

        preview = [f"{os.path.basename(src)}  ->  {os.path.relpath(dst_dir, root)}/" for root, src, dst_dir in planned]
        if not self.ask_dry_run_confirmation("فرز القواعد المخصصة", f"سيتم نقل {len(planned)} ملف وفق القواعد.", preview):
            return

        undo_moves = []
        keep_dirs = set()
        for _root, src, dst_dir in planned:
            if self.stop_event.is_set():
                break
            os.makedirs(dst_dir, exist_ok=True)
            keep_dirs.add(dst_dir)
            item = os.path.basename(src)
            dest = os.path.join(dst_dir, item)
            if os.path.exists(dest):
                base, ext2 = os.path.splitext(item)
                dest = os.path.join(dst_dir, f"{base}_{hashlib.md5(src.encode()).hexdigest()[:6]}{ext2}")
            try:
                shutil.move(safe_fs_path(src), safe_fs_path(dest))
                undo_moves.append({"src": src, "dst": dest})
            except Exception as e:
                self.log(f"[!] خطأ في نقل {item}: {e}")

        self._record_undo_batch("فرز القواعد المخصصة", undo_moves)
        self.log(f"[✓] تم فرز {len(undo_moves)} ملف وفق القواعد.")
        if self.rules_auto_empty_var.get() and not self.stop_event.is_set():
            removed = sum(self._delete_empty_dirs(r, keep=keep_dirs) for r in roots)
            if removed:
                self.log(f"[🧹] تم حذف {removed} مجلد فارغ.")


    # =========================================================================
    # 6. macOS Deep Uninstall Tab
    # =========================================================================
    def setup_uninstall_tab(self):
        is_mac = platform.system() == "Darwin"
        ttk.Label(
            self.tab_uninstall,
            text=(
                "إزالة تطبيق macOS من الجذور: التطبيق + الإعدادات + الكاش + LaunchAgents/Daemons "
                "وContainers. المعاينة (Dry-Run) مفعّلة افتراضياً من الشريط العلوي."
                if is_mac else
                "هذه الميزة مخصّصة لنظام macOS فقط. على Windows/Linux يمكنك استخدامها كمرجع فقط."
            ),
            wraplength=900,
        ).pack(anchor="ne", pady=(0, 8))

        path_row = ttk.Frame(self.tab_uninstall)
        path_row.pack(fill=tk.X, pady=4)
        ttk.Label(path_row, text="مسار التطبيق (.app):").pack(side=tk.RIGHT, padx=(8, 4))
        self.uninstall_app_var = tk.StringVar()
        ttk.Entry(path_row, textvariable=self.uninstall_app_var, width=62).pack(side=tk.RIGHT, padx=4, fill=tk.X, expand=True)
        ttk.Button(path_row, text="📂 اختيار…", command=self._pick_macos_app).pack(side=tk.LEFT, padx=4)
        ttk.Button(path_row, text="📋 قائمة التطبيقات", command=self._list_installed_apps_dialog).pack(side=tk.LEFT, padx=4)

        opts = ttk.Frame(self.tab_uninstall)
        opts.pack(fill=tk.X, pady=6)
        self.uninstall_sudo_var = tk.BooleanVar(value=False)
        ttk.Checkbutton(
            opts,
            text="السماح بـ sudo عند فشل الصلاحيات (ملفات النظام في /Library)",
            variable=self.uninstall_sudo_var,
        ).pack(anchor="ne")
        self.uninstall_quit_var = tk.BooleanVar(value=True)
        ttk.Checkbutton(
            opts,
            text="إغلاق التطبيق تلقائياً قبل الحذف (via osascript)",
            variable=self.uninstall_quit_var,
        ).pack(anchor="ne")

        actions = ttk.Frame(self.tab_uninstall)
        actions.pack(anchor="e", pady=8)
        ttk.Button(
            actions,
            text="🔍 فحص البقايا (معاينة)",
            command=lambda: self.run_in_thread(self.worker_uninstall_scan),
        ).pack(side=tk.LEFT, padx=6)
        ttk.Button(
            actions,
            text="🧨 تنفيذ الإزالة العميقة",
            style="Accent.TButton",
            command=lambda: self.run_in_thread(self.worker_uninstall_apply),
        ).pack(side=tk.LEFT, padx=6)

        list_frame = ttk.LabelFrame(self.tab_uninstall, text="الملفات/المجلدات المكتشفة", padding=6)
        list_frame.pack(fill=tk.BOTH, expand=True, pady=6)
        cols = ("kind", "size", "path")
        self.uninstall_tree = ttk.Treeview(list_frame, columns=cols, show="headings", height=12)
        self.uninstall_tree.heading("kind", text="النوع")
        self.uninstall_tree.heading("size", text="الحجم")
        self.uninstall_tree.heading("path", text="المسار")
        self.uninstall_tree.column("kind", width=80, anchor="center")
        self.uninstall_tree.column("size", width=100, anchor="e")
        self.uninstall_tree.column("path", width=680, anchor="w")
        scroll = ttk.Scrollbar(list_frame, orient="vertical", command=self.uninstall_tree.yview)
        self.uninstall_tree.configure(yscrollcommand=scroll.set)
        self.uninstall_tree.pack(side=tk.LEFT, fill=tk.BOTH, expand=True)
        scroll.pack(side=tk.RIGHT, fill=tk.Y)

        self._uninstall_items = []  # last scan results

    def _pick_macos_app(self):
        # On macOS, askdirectory often selects .app bundles better than askopenfilename.
        path = filedialog.askdirectory(title="اختر تطبيق .app من /Applications")
        if path:
            if not path.endswith(".app"):
                # user may have selected a folder containing the app
                self.log(f"[!] المسار المحدد ليس حزمة .app: {path}")
            self.uninstall_app_var.set(path)

    def _list_installed_apps_dialog(self):
        apps = self._list_macos_apps()
        if not apps:
            messagebox.showinfo("التطبيقات", "لم يتم العثور على تطبيقات في /Applications أو ~/Applications.")
            return
        win = tk.Toplevel(self)
        win.title("التطبيقات المثبتة")
        win.geometry("560x420")
        win.transient(self)
        lb = tk.Listbox(win, font=("Arial", 11))
        lb.pack(fill=tk.BOTH, expand=True, padx=10, pady=10)
        for a in apps:
            lb.insert(tk.END, a)
        def choose():
            sel = lb.curselection()
            if not sel:
                return
            self.uninstall_app_var.set(apps[sel[0]])
            win.destroy()
        ttk.Button(win, text="اختيار", command=choose).pack(pady=8)

    @staticmethod
    def _list_macos_apps():
        roots = [Path("/Applications"), Path.home() / "Applications"]
        apps = []
        for root in roots:
            if not root.exists():
                continue
            try:
                for entry in sorted(root.iterdir(), key=lambda p: p.name.lower()):
                    if entry.suffix == ".app" and entry.is_dir():
                        apps.append(str(entry))
            except PermissionError:
                continue
        return apps

    @staticmethod
    def _human_size(n):
        size = float(n)
        for unit in ("B", "KB", "MB", "GB", "TB"):
            if size < 1024:
                return f"{size:.1f} {unit}"
            size /= 1024
        return f"{size:.1f} PB"

    @staticmethod
    def _get_bundle_id(app_path: Path):
        plist_path = app_path / "Contents" / "Info.plist"
        if not plist_path.exists():
            return None
        try:
            with plist_path.open("rb") as f:
                data = plistlib.load(f)
            bid = data.get("CFBundleIdentifier")
            return str(bid) if bid else None
        except Exception:
            return None

    @staticmethod
    def _compute_path_size(target: Path) -> int:
        if not target.exists() and not target.is_symlink():
            return 0
        if target.is_symlink() or target.is_file():
            try:
                return target.lstat().st_size
            except OSError:
                return 0
        total = 0
        try:
            for root, dirs, files in os.walk(target, onerror=lambda _e: None):
                for name in files:
                    p = Path(root) / name
                    try:
                        if p.is_file() or p.is_symlink():
                            total += p.lstat().st_size
                    except OSError:
                        continue
        except OSError:
            pass
        return total

    @staticmethod
    def _build_uninstall_needles(app_name: str, bundle_id):
        base = app_name.lower().strip()
        needles = {base, base.replace(" ", ""), base.replace("-", "")}
        if bundle_id:
            bid = bundle_id.lower().strip()
            needles.add(bid)
            parts = [p for p in bid.split(".") if p]
            if len(parts) >= 2:
                needles.add(parts[-1])
        return {n for n in needles if len(n) >= 2}

    def _find_related_uninstall_paths(self, app_path: Path, bundle_id):
        home = Path.home()
        search_roots = [
            home / "Library" / "Application Support",
            home / "Library" / "Caches",
            home / "Library" / "Preferences",
            home / "Library" / "Containers",
            home / "Library" / "Group Containers",
            home / "Library" / "Saved Application State",
            home / "Library" / "Logs",
            home / "Library" / "LaunchAgents",
            home / "Library" / "HTTPStorages",
            home / "Library" / "WebKit",
            Path("/Library/Application Support"),
            Path("/Library/Caches"),
            Path("/Library/Preferences"),
            Path("/Library/LaunchAgents"),
            Path("/Library/LaunchDaemons"),
        ]
        needles = self._build_uninstall_needles(app_path.stem, bundle_id)
        matches = []
        try:
            seen = {str(app_path.resolve())}
        except OSError:
            seen = {str(app_path)}
        for root in search_roots:
            if not root.exists():
                continue
            try:
                entries = list(root.iterdir())
            except PermissionError:
                continue
            for entry in entries:
                name_l = entry.name.lower()
                if any(needle in name_l for needle in needles):
                    try:
                        key = str(entry.resolve()) if entry.exists() else str(entry)
                    except OSError:
                        key = str(entry)
                    if key not in seen:
                        seen.add(key)
                        matches.append(entry)
        return matches

    def _inspect_macos_app(self, app_input: str):
        app_path = Path(app_input).expanduser()
        if not app_path.exists():
            raise FileNotFoundError(f"التطبيق غير موجود: {app_path}")
        bundle_id = self._get_bundle_id(app_path)
        targets = [app_path] + self._find_related_uninstall_paths(app_path, bundle_id)
        items = []
        for t in targets:
            if t == app_path:
                kind = "app"
            elif t.is_symlink():
                kind = "symlink"
            elif t.is_file():
                kind = "file"
            else:
                kind = "dir"
            items.append({
                "path": str(t),
                "kind": kind,
                "size_bytes": self._compute_path_size(t),
                "exists": t.exists() or t.is_symlink(),
            })
        return app_path, bundle_id, items

    def _populate_uninstall_tree(self, items):
        def _ui():
            for row in self.uninstall_tree.get_children():
                self.uninstall_tree.delete(row)
            for it in items:
                self.uninstall_tree.insert(
                    "",
                    tk.END,
                    values=(it["kind"], self._human_size(it["size_bytes"]), it["path"]),
                )
        self.after(0, _ui)

    def worker_uninstall_scan(self):
        app_input = self.uninstall_app_var.get().strip()
        if not app_input:
            self.log("[-] أدخل مسار تطبيق .app أولاً.")
            return
        try:
            app_path, bundle_id, items = self._inspect_macos_app(app_input)
        except Exception as e:
            self.log(f"[!] فشل الفحص: {e}")
            return
        self._uninstall_items = items
        total = sum(i["size_bytes"] for i in items if i["exists"])
        self.log(
            f"[🔍] {app_path.stem} | Bundle ID: {bundle_id or 'N/A'} | "
            f"{len(items)} عنصر | الحجم الإجمالي ≈ {self._human_size(total)}"
        )
        for it in items:
            flag = "✓" if it["exists"] else "?"
            self.log(f"  {flag} [{it['kind']}] {it['path']} ({self._human_size(it['size_bytes'])})")
        self._populate_uninstall_tree(items)

    def _remove_uninstall_path(self, target: Path, dry_run: bool, allow_sudo: bool):
        if not target.exists() and not target.is_symlink():
            return {"path": str(target), "ok": False, "status": "SKIP_MISSING"}
        if dry_run:
            return {"path": str(target), "ok": True, "status": "DRY_RUN"}
        try:
            if target.is_symlink() or target.is_file():
                target.unlink()
            else:
                shutil.rmtree(target)
            return {"path": str(target), "ok": True, "status": "REMOVED"}
        except PermissionError:
            if allow_sudo and platform.system() == "Darwin":
                res = subprocess.run(
                    ["sudo", "rm", "-rf", str(target)],
                    capture_output=True,
                    text=True,
                    check=False,
                )
                if res.returncode == 0:
                    return {"path": str(target), "ok": True, "status": "REMOVED_SUDO"}
            return {"path": str(target), "ok": False, "status": "FAILED_PERMISSION"}
        except Exception as exc:
            return {"path": str(target), "ok": False, "status": f"FAILED_{type(exc).__name__}"}

    def worker_uninstall_apply(self):
        app_input = self.uninstall_app_var.get().strip()
        if not app_input:
            self.log("[-] أدخل مسار تطبيق .app أولاً.")
            return
        if platform.system() != "Darwin":
            self.log("[!] الإزالة الفعلية متاحة على macOS فقط.")
            return
        try:
            app_path, bundle_id, items = self._inspect_macos_app(app_input)
        except Exception as e:
            self.log(f"[!] فشل الفحص: {e}")
            return
        self._uninstall_items = items
        self._populate_uninstall_tree(items)

        total = sum(i["size_bytes"] for i in items if i["exists"])
        preview = [f"{i['kind']}: {i['path']} ({self._human_size(i['size_bytes'])})" for i in items]
        dry = self.dry_run_var.get()
        title = "معاينة إزالة عميقة" if dry else "تأكيد الإزالة العميقة"
        summary = (
            f"{'معاينة فقط — لن يُحذف شيء' if dry else 'تحذير: حذف نهائي'} | "
            f"{app_path.stem} | {len(items)} عنصر | ≈ {self._human_size(total)}"
        )

        # Always show preview list when dry-run checkbox is on.
        if dry:
            if not self.ask_dry_run_confirmation(title, summary, preview):
                self.log("[⏹] ألغى المستخدم المعاينة.")
                return
        else:
            # Destructive path: hard confirmation dialog (cannot be undone).
            confirmed = {"ok": False}
            done = threading.Event()

            def _ask():
                confirmed["ok"] = messagebox.askyesno(
                    "تأكيد نهائي — حذف من الجذور",
                    f"سيتم حذف التطبيق وبقاياه نهائياً:\n{app_path}\n\n"
                    f"Bundle ID: {bundle_id or 'N/A'}\nالعناصر: {len(items)}\n"
                    f"الحجم ≈ {self._human_size(total)}\n\nلا يمكن التراجع. هل تريد المتابعة؟",
                    icon="warning",
                )
                done.set()

            self.after(0, _ask)
            done.wait()
            if not confirmed["ok"]:
                self.log("[⏹] ألغى المستخدم الإزالة العميقة.")
                return

        if not dry and self.uninstall_quit_var.get():
            try:
                subprocess.run(
                    ["osascript", "-e", f'tell application "{app_path.stem}" to quit'],
                    stdout=subprocess.DEVNULL,
                    stderr=subprocess.DEVNULL,
                    check=False,
                )
                self.log(f"[⏹] طُلب إغلاق {app_path.stem}")
            except Exception as e:
                self.log(f"[!] تعذر إغلاق التطبيق: {e}")

        allow_sudo = self.uninstall_sudo_var.get()
        removed = 0
        failed = 0
        for it in items:
            if self.stop_event.is_set():
                break
            res = self._remove_uninstall_path(Path(it["path"]), dry_run=dry, allow_sudo=allow_sudo)
            status = res["status"]
            if status in ("REMOVED", "REMOVED_SUDO", "DRY_RUN"):
                removed += 1
            else:
                failed += 1
            self.log(f"[{status}] {res['path']}")

        mode = "معاينة" if dry else "تنفيذ"
        self.log(f"[🎉] اكتملت الإزالة العميقة ({mode}): ناجح={removed} | فشل/تخطّي={failed}")



if __name__ == "__main__":
    app = FileCraftDesktopApp()
    app.mainloop()
