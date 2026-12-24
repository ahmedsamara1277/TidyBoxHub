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
    return MaterialApp(
      title: 'TidyBoxHub Suite',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(colorSchemeSeed: Colors.indigo, useMaterial3: true),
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

  DedupMode _mode = DedupMode.exactContent;
  bool _quarantineDuplicates = true;
  int _minSizeKb = 0;
  bool _busy = false;
  String _status = 'جاهز — اختر مجلداً للفحص الكامل (Dry-Run + SHA-256 + Rules + Undo)';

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

  Future<void> _scanAndPreview() async {
    final dir = await FilePicker.platform.getDirectoryPath(dialogTitle: 'Select Folder');
    if (dir == null) return;

    setState(() {
      _busy = true;
      _status = 'جاري الفحص...';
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
          setState(() => _status = 'تم فحص $count ملف — $name');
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
        _status = 'ملفات: ${report.totalFiles} | مكررات: ${report.duplicateCount} | خطة Dry-Run: ${plan.length}';
      });
    } catch (e) {
      setState(() {
        _busy = false;
        _status = 'خطأ أثناء الفحص: $e';
      });
    }
  }

  Future<void> _executePlanWithUndo() async {
    if (_plan.isEmpty) return;
    setState(() {
      _busy = true;
      _status = 'جاري تنفيذ الخطة وتسجيل Undo Journal...';
    });
    final batch = await TidyEngine.executePlan(_plan, undoJournalFile: await _journalFile());
    await _refreshUndoJournal();
    setState(() {
      _busy = false;
      _plan = [];
      _status = 'تم تنفيذ ${batch.moves.length} عملية — يمكنك التراجع من تبويب Undo';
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
      _status = 'تم استعادة $restored ملفاً';
    });
  }

  Future<void> _exportReports() async {
    if (_report == null) return;
    final dir = await getApplicationDocumentsDirectory();
    final jsonFile = File(p.join(dir.path, 'tidyboxhub_report.json'));
    final csvFile = File(p.join(dir.path, 'tidyboxhub_report.csv'));
    final htmlFile = File(p.join(dir.path, 'tidyboxhub_report.html'));

    await jsonFile.writeAsString(const JsonEncoder.withIndent('  ').convert(_report!.toJson()));
    await csvFile.writeAsString(TidyEngine.exportCsv(_report!));
    await htmlFile.writeAsString(TidyEngine.exportHtmlReport(_report!));

    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text('تم تصدير JSON + CSV + HTML إلى ${dir.path}')),
    );
  }

  @override
  Widget build(BuildContext context) {
    final entries = _report?.entries ?? const <FileEntry>[];
    final dups = entries.where((e) => e.isDuplicate).toList();

    return Scaffold(
      appBar: AppBar(
        title: const Text('TidyBoxHub Full Parity'),
        actions: [
          IconButton(onPressed: _report == null || _busy ? null : _exportReports, icon: const Icon(Icons.file_download)),
          IconButton(onPressed: _plan.isEmpty || _busy ? null : _executePlanWithUndo, icon: const Icon(Icons.play_arrow)),
        ],
        bottom: TabBar(
          controller: _tabs,
          tabs: [
            Tab(text: 'فحص (${entries.length})'),
            Tab(text: 'مكررات (${dups.length})'),
            Tab(text: 'Dry-Run (${_plan.length})'),
            Tab(text: 'Undo (${_undoBatches.length})'),
          ],
        ),
      ),
      body: Column(
        children: [
          Padding(
            padding: const EdgeInsets.all(10),
            child: Column(
              children: [
                Row(
                  children: [
                    Expanded(
                      child: FilledButton.icon(
                        onPressed: _busy ? null : _scanAndPreview,
                        icon: const Icon(Icons.folder_open),
                        label: const Text('فحص + معاينة Dry-Run'),
                      ),
                    ),
                    const SizedBox(width: 8),
                    DropdownButton<DedupMode>(
                      value: _mode,
                      items: const [
                        DropdownMenuItem(value: DedupMode.exactContent, child: Text('SHA-256')),
                        DropdownMenuItem(value: DedupMode.similarImages, child: Text('dHash صور')),
                      ],
                      onChanged: _busy ? null : (v) => setState(() => _mode = v ?? DedupMode.exactContent),
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                Row(
                  children: [
                    Expanded(
                      child: TextField(
                        controller: _excludeCtrl,
                        decoration: const InputDecoration(
                          isDense: true,
                          border: OutlineInputBorder(),
                          labelText: 'استثناءات (مفصولة بفاصلة)',
                        ),
                      ),
                    ),
                    const SizedBox(width: 8),
                    FilterChip(
                      label: const Text('عزل المكررات'),
                      selected: _quarantineDuplicates,
                      onSelected: (v) => setState(() => _quarantineDuplicates = v),
                    ),
                  ],
                ),
              ],
            ),
          ),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 12),
            child: Align(alignment: Alignment.centerRight, child: Text(_status)),
          ),
          if (_busy) const LinearProgressIndicator(),
          Expanded(
            child: TabBarView(
              controller: _tabs,
              children: [
                ListView.builder(
                  itemCount: entries.length,
                  itemBuilder: (_, i) {
                    final e = entries[i];
                    return ListTile(
                      leading: Icon(e.isDuplicate ? Icons.copy : Icons.description),
                      title: Text(e.name, maxLines: 1, overflow: TextOverflow.ellipsis),
                      subtitle: Text('${e.category} • ${e.sizeBytes} B • ${e.fullHash.substring(0, 10)}'),
                      trailing: e.isDuplicate ? const Chip(label: Text('مكرر')) : null,
                    );
                  },
                ),
                ListView.builder(
                  itemCount: dups.length,
                  itemBuilder: (_, i) {
                    final e = dups[i];
                    return ListTile(
                      leading: const Icon(Icons.copy),
                      title: Text(e.name),
                      subtitle: Text('${e.similarityReason ?? "Dup"} → ${e.duplicateOf ?? ""}'),
                    );
                  },
                ),
                ListView.builder(
                  itemCount: _plan.length,
                  itemBuilder: (_, i) {
                    final item = _plan[i];
                    return ListTile(
                      leading: const Icon(Icons.swap_horiz),
                      title: Text('[${item.category}] ${p.basename(item.from)}'),
                      subtitle: Text('${item.from}  →  ${item.to}'),
                    );
                  },
                ),
                ListView.builder(
                  itemCount: _undoBatches.length,
                  itemBuilder: (_, i) {
                    final b = _undoBatches[i];
                    return ListTile(
                      leading: const Icon(Icons.history),
                      title: Text('دفعة ${b.batchId} (${b.moves.length} ملف)'),
                      subtitle: Text(b.createdAtIso),
                      trailing: TextButton(
                        onPressed: _busy ? null : () => _undo(b),
                        child: const Text('تراجع'),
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
