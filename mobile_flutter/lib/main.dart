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
      title: 'TidyBoxHub Suite',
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
        cardTheme: CardTheme(
          color: Colors.white,
          elevation: 0,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(14),
            side: const BorderSide(color: Color(0xFFD6E0EB)),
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
  String _status = 'اختر مجلداً أو أدخل مساراً مباشراً لبدء الفحص';

  ScanReport? _report;
  List<MoveActionItem> _plan = [];
  List<UndoBatch> _undoBatches = [];

  @override
  void initState() {
    super.initState();
    _initDefaultPath();
    _refreshUndoJournal();
  }

  Future<void> _initDefaultPath() async {
    try {
      final dir = await getApplicationDocumentsDirectory();
      if (!mounted) return;
      if (_pathCtrl.text.trim().isEmpty) {
        _pathCtrl.text = dir.path;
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

  Future<void> _pickFolder() async {
    try {
      final dir = await FilePicker.platform.getDirectoryPath(dialogTitle: 'اختر مجلد الفحص');
      if (dir == null || dir.trim().isEmpty) {
        setState(() => _status = 'لم يتم اختيار مجلد (يمكنك لصق مسار مباشر ثم الضغط على فحص)');
        return;
      }
      setState(() {
        _pathCtrl.text = dir;
        _status = 'تم تحديد المجلد: $dir';
      });
      await _scanPath(dir);
    } catch (e) {
      setState(() => _status = 'تعذر فتح منتقي المجلدات: $e — استخدم المسار المباشر');
    }
  }

  Future<void> _scanPath(String rawPath) async {
    final dirPath = rawPath.trim();
    if (dirPath.isEmpty) {
      setState(() => _status = 'الرجاء اختيار مجلد أو إدخال مسار صالح');
      return;
    }

    final targetDir = Directory(dirPath);
    if (!await targetDir.exists()) {
      setState(() => _status = 'المجلد غير موجود أو غير متاح للوصول المباشر: $dirPath');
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
          setState(() => _status = 'تم فحص $count ملف • $name');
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
        _status = 'اكتمل الفحص: ${report.totalFiles} ملف • ${report.duplicateCount} مكرر';
      });
    } catch (e) {
      setState(() {
        _busy = false;
        _status = 'خطأ أثناء قراءة المجلد: $e';
      });
    }
  }

  Future<void> _executePlanWithUndo() async {
    if (_plan.isEmpty) return;
    final ok = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('تأكيد تنفيذ خطة التنظيم'),
        content: Text('سيتم نقل ${_plan.length} عنصر مع حفظ سجل Undo للتراجع.'),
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
      _status = 'تم نقل ${batch.moves.length} ملف • متاح للتراجع';
    });
  }

  Future<void> _undo(UndoBatch batch) async {
    setState(() {
      _busy = true;
      _status = 'جاري التراجع عن الدفعة ${batch.batchId}...';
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
      SnackBar(content: Text('تم تصدير JSON + CSV + HTML إلى ${dir.path}')),
    );
  }

  IconData _categoryIcon(String cat) {
    switch (cat) {
      case 'Documents':
        return Icons.description_outlined;
      case 'Images':
        return Icons.image_outlined;
      case 'Archives':
        return Icons.folder_zip_outlined;
      case 'Media':
        return Icons.movie_outlined;
      case 'Code':
        return Icons.code;
      case 'Invoices':
        return Icons.receipt_long_outlined;
      case 'Quarantine':
        return Icons.shield_outlined;
      default:
        return Icons.insert_drive_file_outlined;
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
          title: const Text('TidyBoxHub Suite', style: TextStyle(fontWeight: FontWeight.w700)),
          actions: [
            IconButton(
              tooltip: 'تصدير التقارير',
              onPressed: _report == null || _busy ? null : _exportReports,
              icon: const Icon(Icons.download_outlined),
            ),
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 8),
              child: FilledButton(
                onPressed: _plan.isEmpty || _busy ? null : _executePlanWithUndo,
                child: Text('تنفيذ (${_plan.length})'),
              ),
            ),
          ],
          bottom: TabBar(
            controller: _tabs,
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
                          const SizedBox(width: 8),
                          OutlinedButton.icon(
                            onPressed: _busy ? null : _pickFolder,
                            icon: const Icon(Icons.folder_open),
                            label: const Text('اختيار'),
                          ),
                          const SizedBox(width: 6),
                          FilledButton(
                            onPressed: _busy ? null : () => _scanPath(_pathCtrl.text),
                            child: const Text('فحص'),
                          ),
                        ],
                      ),
                      const SizedBox(height: 10),
                      Row(
                        children: [
                          Expanded(
                            child: TextField(
                              controller: _searchCtrl,
                              onChanged: (_) => setState(() {}),
                              decoration: const InputDecoration(
                                isDense: true,
                                prefixIcon: Icon(Icons.search),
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
                                prefixIcon: Icon(Icons.block),
                                hintText: 'استثناءات (tmp, cache)',
                                border: OutlineInputBorder(),
                              ),
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 10),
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
                        child: Text(_status, style: const TextStyle(fontSize: 13, fontWeight: FontWeight.w500)),
                      ),
                    ],
                  ),
                ),
              ),
            ),
            if (_report != null)
              SizedBox(
                height: 76,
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
            if (_report != null && _report!.categoryCounts.isNotEmpty)
              SizedBox(
                height: 46,
                child: ListView(
                  scrollDirection: Axis.horizontal,
                  padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                  children: [
                    Padding(
                      padding: const EdgeInsets.only(left: 6),
                      child: ChoiceChip(
                        label: const Text('الكل'),
                        selected: _selectedCategory == 'ALL',
                        onSelected: (_) => setState(() => _selectedCategory = 'ALL'),
                      ),
                    ),
                    ..._report!.categoryCounts.entries.map(
                      (e) => Padding(
                        padding: const EdgeInsets.only(left: 6),
                        child: ChoiceChip(
                          label: Text('${e.key} (${e.value})'),
                          selected: _selectedCategory == e.key,
                          onSelected: (_) => setState(() => _selectedCategory = e.key),
                        ),
                      ),
                    ),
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
                          leading: Icon(_categoryIcon(e.category)),
                          title: Text(e.name, maxLines: 1, overflow: TextOverflow.ellipsis),
                          subtitle: Text('${e.category} • ${_fmtBytes(e.sizeBytes)} • ${e.fullHash.substring(0, 12)}'),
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
                          leading: const Icon(Icons.copy_all_outlined),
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
                          leading: Icon(_categoryIcon(item.category)),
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
                          leading: const Icon(Icons.history),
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
      width: 136,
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
          Text(value, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w700, color: Color(0xFF0F4C81))),
        ],
      ),
    );
  }
}
