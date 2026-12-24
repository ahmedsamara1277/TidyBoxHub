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
    const seed = Color(0xFF38BDF8);
    return MaterialApp(
      title: 'TidyBoxHub Suite',
      debugShowCheckedModeBanner: false,
      themeMode: ThemeMode.dark,
      darkTheme: ThemeData(
        useMaterial3: true,
        brightness: Brightness.dark,
        colorScheme: ColorScheme.fromSeed(
          seedColor: seed,
          brightness: Brightness.dark,
          surface: const Color(0xFF0B1120),
        ),
        scaffoldBackgroundColor: const Color(0xFF070C17),
        cardTheme: CardThemeData(
          color: const Color(0xFF111827),
          elevation: 0,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(16),
            side: const BorderSide(color: Color(0xFF1F2937)),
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
  final TextEditingController _excludeCtrl = TextEditingController();
  final TextEditingController _searchCtrl = TextEditingController();

  DedupMode _mode = DedupMode.exactContent;
  bool _quarantineDuplicates = true;
  int _minSizeKb = 0;
  String _selectedCategory = 'ALL';
  bool _busy = false;
  String _status = 'جاهز — اختر مجلداً للفحص الكامل';

  ScanReport? _report;
  List<MoveActionItem> _plan = [];
  List<UndoBatch> _undoBatches = [];

  @override
  void initState() {
    super.initState();
    _refreshUndoJournal();
  }

  @override
  void dispose() {
    _tabs.dispose();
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

  Future<void> _scanAndPreview() async {
    final dir = await FilePicker.platform.getDirectoryPath(dialogTitle: 'Select Folder');
    if (dir == null) return;

    setState(() {
      _busy = true;
      _selectedCategory = 'ALL';
      _status = 'جاري فحص الملفات وحساب البصمات...';
    });

    final excludes = _excludeCtrl.text.split(',').map((s) => s.trim()).where((s) => s.isNotEmpty).toList();

    try {
      final report = await TidyEngine.scanDirectory(
        dir,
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
        p.join(dir, 'TidyBoxHub_Organized'),
        quarantineDuplicates: _quarantineDuplicates,
      );
      setState(() {
        _report = report;
        _plan = plan;
        _busy = false;
        _status = 'اكتمل الفحص • ${report.totalFiles} ملف • ${report.duplicateCount} مكرر';
      });
    } catch (e) {
      setState(() {
        _busy = false;
        _status = 'تعذر الفحص: $e';
      });
    }
  }

  Future<void> _executePlanWithUndo() async {
    if (_plan.isEmpty) return;
    final ok = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('تأكيد تنفيذ خطة التنظيم'),
        content: Text('سيتم نقل ${_plan.length} عنصر مع حفظ سجل Undo كامل للتراجع.'),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('إلغاء')),
          FilledButton(onPressed: () => Navigator.pop(ctx, true), child: const Text('تنفيذ')),
        ],
      ),
    );
    if (ok != true) return;

    setState(() {
      _busy = true;
      _status = 'جاري التنفيذ وتسجيل Undo...';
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
      _status = 'جاري استعادة الدفعة ${batch.batchId}...';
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
        return Icons.description_rounded;
      case 'Images':
        return Icons.image_rounded;
      case 'Archives':
        return Icons.folder_zip_rounded;
      case 'Media':
        return Icons.movie_creation_rounded;
      case 'Code':
        return Icons.code_rounded;
      case 'Invoices':
        return Icons.receipt_long_rounded;
      case 'Quarantine':
        return Icons.shield_rounded;
      default:
        return Icons.insert_drive_file_rounded;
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

    return Scaffold(
      appBar: AppBar(
        title: Row(
          children: [
            Container(
              padding: const EdgeInsets.all(8),
              decoration: BoxDecoration(
                color: const Color(0xFF38BDF8).withValues(alpha: 0.16),
                borderRadius: BorderRadius.circular(10),
              ),
              child: const Icon(Icons.auto_awesome_mosaic_rounded, color: Color(0xFF38BDF8), size: 20),
            ),
            const SizedBox(width: 10),
            const Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text('TidyBoxHub Full Parity', style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700)),
                Text('SHA-256 • dHash • Dry-Run • Undo', style: TextStyle(fontSize: 11, color: Colors.white60)),
              ],
            ),
          ],
        ),
        actions: [
          IconButton(
            tooltip: 'تصدير JSON / CSV / HTML',
            onPressed: _report == null || _busy ? null : _exportReports,
            icon: const Icon(Icons.download_rounded),
          ),
          FilledButton.icon(
            onPressed: _plan.isEmpty || _busy ? null : _executePlanWithUndo,
            icon: const Icon(Icons.play_arrow_rounded, size: 18),
            label: Text('تنفيذ (${_plan.length})'),
          ),
          const SizedBox(width: 8),
        ],
        bottom: TabBar(
          controller: _tabs,
          isScrollable: true,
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
            padding: const EdgeInsets.fromLTRB(12, 12, 12, 8),
            child: Card(
              child: Padding(
                padding: const EdgeInsets.all(12),
                child: Column(
                  children: [
                    Row(
                      children: [
                        Expanded(
                          child: FilledButton.icon(
                            onPressed: _busy ? null : _scanAndPreview,
                            icon: const Icon(Icons.folder_open_rounded),
                            label: const Text('فحص مجلد + معاينة'),
                          ),
                        ),
                        const SizedBox(width: 8),
                        SegmentedButton<DedupMode>(
                          segments: const [
                            ButtonSegment(value: DedupMode.exactContent, label: Text('SHA-256')),
                            ButtonSegment(value: DedupMode.similarImages, label: Text('dHash')),
                          ],
                          selected: {_mode},
                          onSelectionChanged: _busy ? null : (s) => setState(() => _mode = s.first),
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
                              prefixIcon: Icon(Icons.search_rounded, size: 18),
                              hintText: 'بحث بالاسم أو SHA-256...',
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
                              prefixIcon: Icon(Icons.block_rounded, size: 18),
                              hintText: 'استثناءات (tmp, cache)',
                              border: OutlineInputBorder(),
                            ),
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 10),
                    Row(
                      children: [
                        FilterChip(
                          label: const Text('عزل المكررات'),
                          selected: _quarantineDuplicates,
                          onSelected: _busy ? null : (v) => setState(() => _quarantineDuplicates = v),
                        ),
                        const SizedBox(width: 8),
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
                        const Spacer(),
                        Flexible(
                          child: Text(
                            _status,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: const TextStyle(fontSize: 12, color: Colors.white70),
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
            ),
          ),
          if (_report != null)
            SizedBox(
              height: 82,
              child: ListView(
                scrollDirection: Axis.horizontal,
                padding: const EdgeInsets.symmetric(horizontal: 12),
                children: [
                  _StatCard(title: 'إجمالي الملفات', value: '${_report!.totalFiles}', accent: const Color(0xFF38BDF8)),
                  _StatCard(title: 'الحجم الكلي', value: _fmtBytes(_report!.totalBytes), accent: const Color(0xFF818CF8)),
                  _StatCard(title: 'المكررات', value: '${_report!.duplicateCount}', accent: const Color(0xFFF59E0B)),
                  _StatCard(title: 'توفير متوقع', value: _fmtBytes(_report!.reclaimedBytes), accent: const Color(0xFF34D399)),
                ],
              ),
            ),
          if (_report != null && _report!.categoryCounts.isNotEmpty)
            SizedBox(
              height: 44,
              child: ListView(
                scrollDirection: Axis.horizontal,
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                children: [
                  Padding(
                    padding: const EdgeInsets.only(right: 6),
                    child: ChoiceChip(
                      label: const Text('الكل'),
                      selected: _selectedCategory == 'ALL',
                      onSelected: (_) => setState(() => _selectedCategory = 'ALL'),
                    ),
                  ),
                  ..._report!.categoryCounts.entries.map(
                    (e) => Padding(
                      padding: const EdgeInsets.only(right: 6),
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
                        leading: Icon(_categoryIcon(e.category), color: const Color(0xFF38BDF8)),
                        title: Text(e.name, maxLines: 1, overflow: TextOverflow.ellipsis),
                        subtitle: Text('${e.category} • ${_fmtBytes(e.sizeBytes)} • ${e.fullHash.substring(0, 12)}'),
                        trailing: e.isDuplicate
                            ? const Chip(
                                label: Text('مكرر'),
                                visualDensity: VisualDensity.compact,
                              )
                            : null,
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
                        leading: const Icon(Icons.copy_rounded, color: Color(0xFFF59E0B)),
                        title: Text(e.name, maxLines: 1, overflow: TextOverflow.ellipsis),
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
                        leading: Icon(_categoryIcon(item.category), color: const Color(0xFF34D399)),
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
                        leading: const Icon(Icons.history_rounded, color: Color(0xFF818CF8)),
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
    );
  }
}

class _StatCard extends StatelessWidget {
  final String title;
  final String value;
  final Color accent;

  const _StatCard({required this.title, required this.value, required this.accent});

  @override
  Widget build(BuildContext context) {
    return Container(
      width: 148,
      margin: const EdgeInsets.only(right: 8),
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: const Color(0xFF111827),
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: accent.withValues(alpha: 0.35)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Text(title, style: const TextStyle(fontSize: 11, color: Colors.white60)),
          const SizedBox(height: 4),
          Text(value, style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700, color: accent)),
        ],
      ),
    );
  }
}
