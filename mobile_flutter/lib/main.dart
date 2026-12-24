import 'dart:convert';
import 'dart:io';
import 'package:file_picker/file_picker.dart';
import 'package:flutter/material.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';
import 'engine/tidy_engine.dart';

void main() {
  runApp(const TidyBoxHubApp());
}

class TidyBoxHubApp extends StatelessWidget {
  const TidyBoxHubApp({super.key});

  @override
  Widget build(BuildContext context) {
    const primary = Color(0xFF0F4C81);
    return MaterialApp(
      title: 'TidyBoxHub',
      debugShowCheckedModeBanner: false,
      themeMode: ThemeMode.light,
      theme: ThemeData(
        useMaterial3: true,
        brightness: Brightness.light,
        colorScheme: ColorScheme.fromSeed(
          seedColor: primary,
          brightness: Brightness.light,
          surface: Colors.white,
        ),
        scaffoldBackgroundColor: const Color(0xFFF3F6FA),
        cardTheme: const CardThemeData(
          color: Colors.white,
          elevation: 0,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.all(Radius.circular(14)),
            side: BorderSide(color: Color(0xFFD6E0EB)),
          ),
        ),
      ),
      home: const TidySuiteScreen(),
    );
  }
}

class TidySuiteScreen extends StatefulWidget {
  const TidySuiteScreen({super.key});

  @override
  State<TidySuiteScreen> createState() => _TidySuiteScreenState();
}

class _TidySuiteScreenState extends State<TidySuiteScreen> with SingleTickerProviderStateMixin {
  late final TabController _tabs = TabController(length: 4, vsync: this);
  final List<TidyRule> _rules = TidyEngine.defaultRules();
  final TextEditingController _pathCtrl = TextEditingController();
  final TextEditingController _excludeCtrl = TextEditingController();
  final TextEditingController _searchCtrl = TextEditingController();

  DedupMode _mode = DedupMode.exactContent;
  bool _quarantineDuplicates = true;
  int _minSizeKb = 0;
  String _selectedCategory = 'ALL';
  bool _busy = false;
  String _status = 'اختر مجلداً آمناً لبدء الفحص';

  ScanReport? _report;
  List<MoveActionItem> _plan = [];
  List<UndoBatch> _undoBatches = [];

  @override
  void initState() {
    super.initState();
    _initSafePath();
    _refreshUndoJournal();
  }

  Future<void> _initSafePath() async {
    try {
      final dir = await getApplicationDocumentsDirectory();
      if (!mounted) return;
      final candidate = dir.path.trim();
      if (candidate.isNotEmpty && candidate != '/') {
        setState(() {
          _pathCtrl.text = candidate;
          _status = 'المسار الافتراضي الآمن جاهز: $candidate';
        });
      }
    } catch (_) {}
  }

  @override
  void dispose() {
    _tabs.dispose();
    _pathCtrl.dispose();
    _excludeCtrl.dispose();
    _searchCtrl.dispose();
    super.dispose();
  }

  Future<File> _journalFile() async {
    final dir = await getApplicationDocumentsDirectory();
    return File(p.join(dir.path, 'tidyboxhub_undo_journal.json'));
  }

  Future<void> _refreshUndoJournal() async {
    final batches = await TidyEngine.loadUndoJournal(await _journalFile());
    if (!mounted) return;
    setState(() => _undoBatches = batches);
  }

  String _fmtBytes(int bytes) {
    if (bytes < 1024) return '$bytes B';
    if (bytes < 1024 * 1024) return '${(bytes / 1024).toStringAsFixed(1)} KB';
    if (bytes < 1024 * 1024 * 1024) return '${(bytes / (1024 * 1024)).toStringAsFixed(1)} MB';
    return '${(bytes / (1024 * 1024 * 1024)).toStringAsFixed(2)} GB';
  }

  Future<void> _setQuickPath(String path) async {
    final d = Directory(path);
    if (!await d.exists()) {
      setState(() => _status = 'المجلد غير متاح على هذا الجهاز: $path');
      return;
    }
    setState(() {
      _pathCtrl.text = path;
      _status = 'تم تحديد: $path';
    });
  }

  Future<void> _pickFolder() async {
    try {
      final dir = await FilePicker.platform.getDirectoryPath(dialogTitle: 'اختر مجلد الفحص');
      if (dir == null || dir.trim().isEmpty || dir.trim() == '/') {
        setState(() => _status = 'لم يتم اختيار مجلد صالح (تجنب /)');
        return;
      }
      setState(() {
        _pathCtrl.text = dir;
        _status = 'تم تحديد المجلد: $dir';
      });
      await _scanPath(dir);
    } catch (e) {
      setState(() => _status = 'تعذر فتح منتقي المجلدات: $e');
    }
  }

  Future<void> _scanPath(String rawPath) async {
    final dirPath = rawPath.trim();
    if (dirPath.isEmpty || dirPath == '/') {
      setState(() => _status = 'ممنوع فحص جذر النظام /. اختر مجلد التطبيق أو Download');
      return;
    }

    final targetDir = Directory(dirPath);
    if (!await targetDir.exists()) {
      setState(() => _status = 'المجلد غير موجود أو غير مسموح: $dirPath');
      return;
    }

    setState(() {
      _busy = true;
      _selectedCategory = 'ALL';
      _status = 'جاري فحص الملفات...';
    });

    final excludes = _excludeCtrl.text.split(',').map((s) => s.trim()).where((s) => s.isNotEmpty).toList();

    try {
      final report = await TidyEngine.scanDirectory(
        dirPath,
        rules: _rules,
        mode: _mode,
        minSizeBytes: _minSizeKb * 1024,
        excludePatterns: excludes,
        onProgress: (count, name) {
          if (!mounted) return;
          setState(() => _status = 'فحص $count ملف • $name');
        },
      );
      final plan = TidyEngine.buildDryRunPlan(
        report,
        p.join(dirPath, 'TidyBoxHub_Organized'),
        quarantineDuplicates: _quarantineDuplicates,
      );
      setState(() {
        _report = report;
        _plan = plan;
        _busy = false;
        _status = 'اكتمل: ${report.totalFiles} ملف • ${report.duplicateCount} مكرر';
      });
    } catch (e) {
      setState(() {
        _busy = false;
        _status = 'تعذر قراءة المجلد: $e';
      });
    }
  }

  Future<void> _executePlanWithUndo() async {
    if (_plan.isEmpty) return;
    final ok = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('تأكيد تنفيذ خطة التنظيم'),
        content: Text('سيتم نقل ${_plan.length} عنصر مع حفظ سجل Undo.'),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('إلغاء')),
          FilledButton(onPressed: () => Navigator.pop(ctx, true), child: const Text('تنفيذ')),
        ],
      ),
    );
    if (ok != true) return;

    setState(() {
      _busy = true;
      _status = 'جاري التنفيذ...';
    });
    final batch = await TidyEngine.executePlan(_plan, undoJournalFile: await _journalFile());
    await _refreshUndoJournal();
    setState(() {
      _busy = false;
      _plan = [];
      _status = 'تم نقل ${batch.moves.length} ملف';
    });
  }

  Future<void> _undo(UndoBatch batch) async {
    setState(() {
      _busy = true;
      _status = 'جاري التراجع...';
    });
    final restored = await TidyEngine.undoBatch(batch, await _journalFile());
    await _refreshUndoJournal();
    setState(() {
      _busy = false;
      _status = 'تمت استعادة $restored ملف';
    });
  }

  Future<void> _exportReports() async {
    if (_report == null) return;
    final dir = await getApplicationDocumentsDirectory();
    await File(p.join(dir.path, 'tidyboxhub_report.json'))
        .writeAsString(const JsonEncoder.withIndent('  ').convert(_report!.toJson()));
    await File(p.join(dir.path, 'tidyboxhub_report.csv')).writeAsString(TidyEngine.exportCsv(_report!));
    await File(p.join(dir.path, 'tidyboxhub_report.html')).writeAsString(TidyEngine.exportHtmlReport(_report!));
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text('تم التصدير إلى ${dir.path}')),
    );
  }

  String _catBadge(String cat) {
    switch (cat) {
      case 'Documents':
        return 'DOC';
      case 'Images':
        return 'IMG';
      case 'Archives':
        return 'ZIP';
      case 'Media':
        return 'MED';
      case 'Code':
        return 'CODE';
      case 'Invoices':
        return 'INV';
      case 'Quarantine':
        return 'QRN';
      default:
        return 'FILE';
    }
  }

  @override
  Widget build(BuildContext context) {
    final allEntries = _report?.entries ?? const <FileEntry>[];
    final q = _searchCtrl.text.trim().toLowerCase();
    final filtered = allEntries.where((e) {
      final catOk = _selectedCategory == 'ALL' || e.category == _selectedCategory;
      final qOk = q.isEmpty || e.name.toLowerCase().contains(q) || e.fullHash.toLowerCase().contains(q);
      return catOk && qOk;
    }).toList();
    final dups = allEntries.where((e) => e.isDuplicate).toList();

    return Directionality(
      textDirection: TextDirection.rtl,
      child: Scaffold(
        appBar: AppBar(
          title: const Text('TidyBoxHub', style: TextStyle(fontWeight: FontWeight.w700, fontSize: 18)),
          actions: [
            TextButton(
              onPressed: _report == null || _busy ? null : _exportReports,
              child: const Text('تصدير'),
            ),
            Padding(
              padding: const EdgeInsets.only(left: 8),
              child: FilledButton(
                onPressed: _plan.isEmpty || _busy ? null : _executePlanWithUndo,
                child: Text('تنفيذ (${_plan.length})'),
              ),
            ),
          ],
          bottom: TabBar(
            controller: _tabs,
            isScrollable: true,
            tabAlignment: TabAlignment.start,
            tabs: [
              Tab(text: 'الملفات (${filtered.length})'),
              Tab(text: 'المكررات (${dups.length})'),
              Tab(text: 'Dry-Run (${_plan.length})'),
              Tab(text: 'Undo (${_undoBatches.length})'),
            ],
          ),
        ),
        body: Column(
          children: [
            if (_busy) const LinearProgressIndicator(minHeight: 3),
            Padding(
              padding: const EdgeInsets.all(12),
              child: Card(
                child: Padding(
                  padding: const EdgeInsets.all(12),
                  child: Column(
                    children: [
                      Row(
                        children: [
                          Expanded(
                            child: TextField(
                              controller: _pathCtrl,
                              decoration: const InputDecoration(
                                isDense: true,
                                labelText: 'مسار المجلد',
                                border: OutlineInputBorder(),
                              ),
                            ),
                          ),
                          const SizedBox(width: 6),
                          OutlinedButton(
                            onPressed: _busy ? null : _pickFolder,
                            child: const Text('اختيار'),
                          ),
                          const SizedBox(width: 6),
                          FilledButton(
                            onPressed: _busy ? null : () => _scanPath(_pathCtrl.text),
                            child: const Text('فحص'),
                          ),
                        ],
                      ),
                      const SizedBox(height: 8),
                      Wrap(
                        spacing: 6,
                        runSpacing: 6,
                        children: [
                          ActionChip(
                            label: const Text('مجلد التطبيق'),
                            onPressed: _busy ? null : _initSafePath,
                          ),
                          ActionChip(
                            label: const Text('Download'),
                            onPressed: _busy ? null : () => _setQuickPath('/storage/emulated/0/Download'),
                          ),
                          ActionChip(
                            label: const Text('Documents'),
                            onPressed: _busy ? null : () => _setQuickPath('/storage/emulated/0/Documents'),
                          ),
                        ],
                      ),
                      const SizedBox(height: 8),
                      Row(
                        children: [
                          Expanded(
                            child: TextField(
                              controller: _searchCtrl,
                              onChanged: (_) => setState(() {}),
                              decoration: const InputDecoration(
                                isDense: true,
                                hintText: 'بحث بالاسم أو SHA-256',
                                border: OutlineInputBorder(),
                              ),
                            ),
                          ),
                          const SizedBox(width: 8),
                          Expanded(
                            child: TextField(
                              controller: _excludeCtrl,
                              decoration: const InputDecoration(
                                isDense: true,
                                hintText: 'استثناءات (tmp, cache)',
                                border: OutlineInputBorder(),
                              ),
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 8),
                      Wrap(
                        spacing: 8,
                        runSpacing: 8,
                        crossAxisAlignment: WrapCrossAlignment.center,
                        children: [
                          DropdownButton<DedupMode>(
                            value: _mode,
                            items: const [
                              DropdownMenuItem(value: DedupMode.exactContent, child: Text('مطابقة SHA-256')),
                              DropdownMenuItem(value: DedupMode.similarImages, child: Text('تشابه صور dHash')),
                            ],
                            onChanged: _busy ? null : (v) => setState(() => _mode = v ?? DedupMode.exactContent),
                          ),
                          DropdownButton<int>(
                            value: _minSizeKb,
                            items: const [
                              DropdownMenuItem(value: 0, child: Text('كل الأحجام')),
                              DropdownMenuItem(value: 100, child: Text('≥ 100 KB')),
                              DropdownMenuItem(value: 1024, child: Text('≥ 1 MB')),
                              DropdownMenuItem(value: 10240, child: Text('≥ 10 MB')),
                            ],
                            onChanged: _busy ? null : (v) => setState(() => _minSizeKb = v ?? 0),
                          ),
                          FilterChip(
                            label: const Text('عزل المكررات'),
                            selected: _quarantineDuplicates,
                            onSelected: _busy ? null : (v) => setState(() => _quarantineDuplicates = v),
                          ),
                        ],
                      ),
                      const SizedBox(height: 8),
                      Align(
                        alignment: Alignment.centerRight,
                        child: Text(_status, style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w600)),
                      ),
                    ],
                  ),
                ),
              ),
            ),
            if (_report != null)
              SizedBox(
                height: 74,
                child: ListView(
                  scrollDirection: Axis.horizontal,
                  padding: const EdgeInsets.symmetric(horizontal: 12),
                  children: [
                    _StatTile(label: 'الملفات', value: '${_report!.totalFiles}'),
                    _StatTile(label: 'الحجم', value: _fmtBytes(_report!.totalBytes)),
                    _StatTile(label: 'المكررات', value: '${_report!.duplicateCount}'),
                    _StatTile(label: 'توفير متوقع', value: _fmtBytes(_report!.reclaimedBytes)),
                  ],
                ),
              ),
            Expanded(
              child: TabBarView(
                controller: _tabs,
                children: [
                  ListView.builder(
                    padding: const EdgeInsets.all(12),
                    itemCount: filtered.length,
                    itemBuilder: (_, i) {
                      final e = filtered[i];
                      return Card(
                        margin: const EdgeInsets.only(bottom: 8),
                        child: ListTile(
                          leading: CircleAvatar(
                            radius: 18,
                            backgroundColor: const Color(0xFFE6EEF6),
                            child: Text(_catBadge(e.category), style: const TextStyle(fontSize: 10, fontWeight: FontWeight.w700)),
                          ),
                          title: Text(e.name, maxLines: 1, overflow: TextOverflow.ellipsis),
                          subtitle: Text('${e.category} • ${_fmtBytes(e.sizeBytes)}'),
                          trailing: e.isDuplicate ? const Chip(label: Text('مكرر')) : null,
                        ),
                      );
                    },
                  ),
                  ListView.builder(
                    padding: const EdgeInsets.all(12),
                    itemCount: dups.length,
                    itemBuilder: (_, i) {
                      final e = dups[i];
                      return Card(
                        margin: const EdgeInsets.only(bottom: 8),
                        child: ListTile(
                          title: Text(e.name),
                          subtitle: Text('${e.similarityReason ?? "Duplicate"} → ${e.duplicateOf ?? ""}'),
                        ),
                      );
                    },
                  ),
                  ListView.builder(
                    padding: const EdgeInsets.all(12),
                    itemCount: _plan.length,
                    itemBuilder: (_, i) {
                      final item = _plan[i];
                      return Card(
                        margin: const EdgeInsets.only(bottom: 8),
                        child: ListTile(
                          title: Text('[${item.category}] ${p.basename(item.from)}'),
                          subtitle: Text('${item.from}\n→ ${item.to}'),
                          isThreeLine: true,
                        ),
                      );
                    },
                  ),
                  ListView.builder(
                    padding: const EdgeInsets.all(12),
                    itemCount: _undoBatches.length,
                    itemBuilder: (_, i) {
                      final b = _undoBatches[i];
                      return Card(
                        margin: const EdgeInsets.only(bottom: 8),
                        child: ListTile(
                          title: Text('دفعة #${b.batchId} (${b.moves.length} ملف)'),
                          subtitle: Text(b.createdAtIso),
                          trailing: FilledButton.tonal(
                            onPressed: _busy ? null : () => _undo(b),
                            child: const Text('تراجع'),
                          ),
                        ),
                      );
                    },
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _StatTile extends StatelessWidget {
  final String label;
  final String value;

  const _StatTile({required this.label, required this.value});

  @override
  Widget build(BuildContext context) {
    return Container(
      width: 132,
      margin: const EdgeInsets.only(left: 8),
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: const Color(0xFFD6E0EB)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Text(label, style: const TextStyle(fontSize: 12, color: Color(0xFF526071))),
          const SizedBox(height: 2),
          Text(value, style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w700, color: Color(0xFF0F4C81))),
        ],
      ),
    );
  }
}
