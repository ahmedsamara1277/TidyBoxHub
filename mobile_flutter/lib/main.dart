import 'dart:convert';
import 'dart:io';
import 'package:crypto/crypto.dart';
import 'package:file_picker/file_picker.dart';
import 'package:flutter/material.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';

void main() {
  runApp(const TidyBoxHubApp());
}

class TidyBoxHubApp extends StatelessWidget {
  const TidyBoxHubApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'TidyBoxHub',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(colorSchemeSeed: Colors.indigo, useMaterial3: true),
      home: const OrganizerScreen(),
    );
  }
}

class ScanItem {
  final String path;
  final String category;
  final String sha256;
  final int size;
  final bool isDuplicate;

  ScanItem({
    required this.path,
    required this.category,
    required this.sha256,
    required this.size,
    required this.isDuplicate,
  });
}

class OrganizerScreen extends StatefulWidget {
  const OrganizerScreen({super.key});

  @override
  State<OrganizerScreen> createState() => _OrganizerScreenState();
}

class _OrganizerScreenState extends State<OrganizerScreen> {
  String? _selectedDir;
  bool _scanning = false;
  List<ScanItem> _items = [];
  String _status = 'اختر مجلداً لبدء الفحص وكشف التكرارات';

  static const Map<String, List<String>> _categories = {
    'Documents': ['.pdf', '.doc', '.docx', '.xls', '.xlsx', '.csv', '.txt', '.md'],
    'Images': ['.jpg', '.jpeg', '.png', '.webp', '.gif', '.heic'],
    'Archives': ['.zip', '.rar', '.7z', '.tar', '.gz'],
    'Media': ['.mp4', '.mov', '.mkv', '.mp3', '.wav'],
    'Code': ['.py', '.js', '.ts', '.dart', '.json', '.html', '.css'],
  };

  String _detectCategory(String ext) {
    final lower = ext.toLowerCase();
    for (final entry in _categories.entries) {
      if (entry.value.contains(lower)) return entry.key;
    }
    return 'Other';
  }

  Future<void> _pickAndScan() async {
    final dir = await FilePicker.platform.getDirectoryPath(dialogTitle: 'Select TidyBoxHub Folder');
    if (dir == null) return;

    setState(() {
      _selectedDir = dir;
      _scanning = true;
      _items = [];
      _status = 'جاري فحص الملفات وحساب SHA-256...';
    });

    final seenHashes = <String>{};
    final results = <ScanItem>[];

    try {
      final root = Directory(dir);
      if (await root.exists()) {
        await for (final entity in root.list(recursive: true, followLinks: false)) {
          if (entity is File) {
            final bytes = await entity.readAsBytes();
            final digest = sha256.convert(bytes).toString();
            final isDup = seenHashes.contains(digest);
            seenHashes.add(digest);
            results.add(ScanItem(
              path: entity.path,
              category: _detectCategory(p.extension(entity.path)),
              sha256: digest,
              size: bytes.length,
              isDuplicate: isDup,
            ));
          }
        }
      }
    } catch (e) {
      setState(() {
        _scanning = false;
        _status = 'تعذر الوصول الكامل للمجلد (تحقق من صلاحيات النظام): $e';
      });
      return;
    }

    setState(() {
      _items = results;
      _scanning = false;
      final dupCount = results.where((x) => x.isDuplicate).length;
      _status = 'اكتمل الفحص: ${results.length} ملف | تكرارات: $dupCount';
    });
  }

  Future<void> _exportReport() async {
    if (_items.isEmpty) return;
    final dir = await getApplicationDocumentsDirectory();
    final outFile = File(p.join(dir.path, 'tidyboxhub_report.json'));
    final payload = _items.map((x) => {
      'path': x.path,
      'category': x.category,
      'sha256': x.sha256,
      'size': x.size,
      'duplicate': x.isDuplicate,
    }).toList();
    await outFile.writeAsString(const JsonEncoder.withIndent('  ').convert(payload));
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text('تم حفظ التقرير: ${outFile.path}')),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('TidyBoxHub Mobile'),
        actions: [
          IconButton(onPressed: _items.isEmpty ? null : _exportReport, icon: const Icon(Icons.download)),
        ],
      ),
      body: Column(
        children: [
          Padding(
            padding: const EdgeInsets.all(12),
            child: Row(
              children: [
                Expanded(
                  child: FilledButton.icon(
                    onPressed: _scanning ? null : _pickAndScan,
                    icon: const Icon(Icons.folder_open),
                    label: const Text('فحص مجلد'),
                  ),
                ),
              ],
            ),
          ),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 12),
            child: Align(
              alignment: Alignment.centerRight,
              child: Text(_status, style: const TextStyle(fontWeight: FontWeight.w600)),
            ),
          ),
          if (_selectedDir != null)
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 4),
              child: Align(
                alignment: Alignment.centerRight,
                child: Text(_selectedDir!, style: const TextStyle(fontSize: 12, color: Colors.grey)),
              ),
            ),
          if (_scanning) const LinearProgressIndicator(),
          Expanded(
            child: ListView.builder(
              itemCount: _items.length,
              itemBuilder: (context, i) {
                final item = _items[i];
                return ListTile(
                  leading: Icon(item.isDuplicate ? Icons.copy : Icons.insert_drive_file),
                  title: Text(p.basename(item.path), maxLines: 1, overflow: TextOverflow.ellipsis),
                  subtitle: Text('${item.category} • ${item.size} B • ${item.sha256.substring(0, 10)}...'),
                  trailing: item.isDuplicate ? const Chip(label: Text('مكرر')) : null,
                );
              },
            ),
          ),
        ],
      ),
    );
  }
}
