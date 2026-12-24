import 'dart:convert';
import 'dart:io';
import 'dart:typed_data';
import 'package:crypto/crypto.dart';
import 'package:path/path.dart' as p;

enum DedupMode { exactContent, similarImages }

enum RuleType { fileExtensions, filenameKeywords, pathFragment }

class TidyRule {
  final String id;
  final String targetCategory;
  final RuleType type;
  final List<String> patterns;
  final bool enabled;

  TidyRule({
    required this.id,
    required this.targetCategory,
    required this.type,
    required this.patterns,
    this.enabled = true,
  });

  Map<String, dynamic> toJson() => {
        'id': id,
        'target_category': targetCategory,
        'type': type.name,
        'patterns': patterns,
        'enabled': enabled,
      };
}

class FileEntry {
  final String path;
  final String name;
  final String ext;
  final String category;
  final int sizeBytes;
  final String partialHash;
  final String fullHash;
  final String? dHashHex;
  final bool isDuplicate;
  final String? duplicateOf;
  final String? similarityReason;

  FileEntry({
    required this.path,
    required this.name,
    required this.ext,
    required this.category,
    required this.sizeBytes,
    required this.partialHash,
    required this.fullHash,
    this.dHashHex,
    required this.isDuplicate,
    this.duplicateOf,
    this.similarityReason,
  });

  Map<String, dynamic> toJson() => {
        'path': path,
        'name': name,
        'ext': ext,
        'category': category,
        'size_bytes': sizeBytes,
        'partial_hash': partialHash,
        'full_hash': fullHash,
        'dhash_hex': dHashHex,
        'is_duplicate': isDuplicate,
        'duplicate_of': duplicateOf,
        'similarity_reason': similarityReason,
      };
}

class MoveActionItem {
  final String from;
  final String to;
  final String category;
  final String reason;

  MoveActionItem({
    required this.from,
    required this.to,
    required this.category,
    required this.reason,
  });

  Map<String, dynamic> toJson() => {
        'from': from,
        'to': to,
        'category': category,
        'reason': reason,
      };
}

class UndoBatch {
  final String batchId;
  final String createdAtIso;
  final List> moves;

  UndoBatch({
    required this.batchId,
    required this.createdAtIso,
    required this.moves,
  });

  Map<String, dynamic> toJson() => {
        'batch_id': batchId,
        'created_at': createdAtIso,
        'moves': moves,
      };

  factory UndoBatch.fromJson(Map<String, dynamic> json) => UndoBatch(
        batchId: json['batch_id'] as String,
        createdAtIso: json['created_at'] as String,
        moves: (json['moves'] as List)
            .map((e) => Map<String, String>.from(e as Map))
            .toList(),
      );
}

class ScanReport {
  final String rootPath;
  final DedupMode mode;
  final int totalFiles;
  final int totalBytes;
  final int duplicateCount;
  final int reclaimedBytes;
  final Map<String, int> categoryCounts;
  final List<FileEntry> entries;

  ScanReport({
    required this.rootPath,
    required this.mode,
    required this.totalFiles,
    required this.totalBytes,
    required this.duplicateCount,
    required this.reclaimedBytes,
    required this.categoryCounts,
    required this.entries,
  });

  Map<String, dynamic> toJson() => {
        'root_path': rootPath,
        'mode': mode.name,
        'total_files': totalFiles,
        'total_bytes': totalBytes,
        'duplicate_count': duplicateCount,
        'reclaimed_bytes': reclaimedBytes,
        'category_counts': categoryCounts,
        'entries': entries.map((e) => e.toJson()).toList(),
      };
}

class TidyEngine {
  static const Set<String> ignoredNames = {'.DS_Store', 'Thumbs.db', '__MACOSX', '.git'};
  static const Set<String> imageExts = {'.jpg', '.jpeg', '.png', '.webp', '.bmp', '.gif'};

  static List<TidyRule> defaultRules() => [
        TidyRule(
          id: 'r_docs',
          targetCategory: 'Documents',
          type: RuleType.fileExtensions,
          patterns: ['.pdf', '.doc', '.docx', '.xls', '.xlsx', '.csv', '.txt', '.md', '.rtf'],
        ),
        TidyRule(
          id: 'r_imgs',
          targetCategory: 'Images',
          type: RuleType.fileExtensions,
          patterns: ['.jpg', '.jpeg', '.png', '.webp', '.gif', '.heic', '.bmp', '.svg'],
        ),
        TidyRule(
          id: 'r_archives',
          targetCategory: 'Archives',
          type: RuleType.fileExtensions,
          patterns: ['.zip', '.rar', '.7z', '.tar', '.gz'],
        ),
        TidyRule(
          id: 'r_media',
          targetCategory: 'Media',
          type: RuleType.fileExtensions,
          patterns: ['.mp4', '.mov', '.mkv', '.avi', '.mp3', '.wav', '.m4a'],
        ),
        TidyRule(
          id: 'r_code',
          targetCategory: 'Code',
          type: RuleType.fileExtensions,
          patterns: ['.py', '.js', '.ts', '.dart', '.json', '.html', '.css', '.sh', '.ps1'],
        ),
        TidyRule(
          id: 'r_invoices',
          targetCategory: 'Invoices',
          type: RuleType.filenameKeywords,
          patterns: ['invoice', 'receipt', 'فاتورة', 'ايصال'],
        ),
      ];

  static String classifyFile(String filePath, List<TidyRule> rules) {
    final lowerPath = filePath.toLowerCase();
    final name = p.basename(filePath).toLowerCase();
    final ext = p.extension(filePath).toLowerCase();

    for (final rule in rules) {
      if (!rule.enabled) continue;
      switch (rule.type) {
        case RuleType.fileExtensions:
          if (rule.patterns.map((e) => e.toLowerCase()).contains(ext)) {
            return rule.targetCategory;
          }
          break;
        case RuleType.filenameKeywords:
          if (rule.patterns.any((kw) => name.contains(kw.toLowerCase()))) {
            return rule.targetCategory;
          }
          break;
        case RuleType.pathFragment:
          if (rule.patterns.any((frag) => lowerPath.contains(frag.toLowerCase()))) {
            return rule.targetCategory;
          }
          break;
      }
    }
    return 'Other';
  }

  static Future<String> partialHash(File file, {int chunkSize = 65536}) async {
    final raf = await file.open(mode: FileMode.read);
    try {
      final len = await raf.length();
      final head = await raf.read(len < chunkSize ? len : chunkSize);
      final digest = sha256.convert(head);
      return '${len}_${digest.toString().substring(0, 16)}';
    } finally {
      await raf.close();
    }
  }

  static Future<String> fullHash(File file) async {
    final digest = await sha256.bind(file.openRead()).first;
    return digest.toString();
  }

  static Future<String?> computeImageDHash(File file) async {
    final ext = p.extension(file.path).toLowerCase();
    if (!imageExts.contains(ext)) return null;
    final bytes = await file.readAsBytes();
    if (bytes.isEmpty) return null;
    // Lightweight deterministic 64-bit structural fingerprint from sampled bytes
    const int bits = 64;
    final samples = List<int>.filled(bits + 1, 0);
    for (int i = 0; i <= bits; i++) {
      final idx = (i * (bytes.length - 1)) ~/ bits;
      samples[i] = bytes[idx];
    }
    int acc = 0;
    for (int i = 0; i < bits; i++) {
      acc = (acc << 1) | (samples[i] > samples[i + 1] ? 1 : 0);
    }
    return (acc & 0xFFFFFFFFFFFFFFFF).toRadixString(16).padLeft(16, '0');
  }

  static int hammingDistanceHex(String? a, String? b) {
    if (a == null || b == null || a.length != b.length) return 64;
    int dist = 0;
    for (int i = 0; i < a.length; i++) {
      final va = int.tryParse(a[i], radix: 16) ?? 0;
      final vb = int.tryParse(b[i], radix: 16) ?? 0;
      int xor = va ^ vb;
      while (xor > 0) {
        dist += xor & 1;
        xor >>= 1;
      }
    }
    return dist;
  }

  static Future<ScanReport> scanDirectory(
    String rootPath, {
    List<TidyRule>? rules,
    DedupMode mode = DedupMode.exactContent,
    int similarityThreshold = 6,
    int minSizeBytes = 0,
    List<String> excludePatterns = const [],
    void Function(int count, String current)? onProgress,
  }) async {
    final activeRules = rules ?? defaultRules();
    final root = Directory(rootPath);
    final entries = <FileEntry>[];
    final categoryCounts = <String, int>{};

    final seenPartial = <String, List<File>>{};
    final seenFullHash = <String, String>{};
    final seenDHashes = <String, String>{};

    int totalBytes = 0;
    int duplicateCount = 0;
    int reclaimedBytes = 0;
    int count = 0;

    await for (final entity in root.list(recursive: true, followLinks: false)) {
      if (entity is! File) continue;
      final name = p.basename(entity.path);
      if (ignoredNames.contains(name)) continue;
      if (excludePatterns.any((ex) => ex.trim().isNotEmpty && entity.path.toLowerCase().contains(ex.toLowerCase()))) {
        continue;
      }

      final stat = await entity.stat();
      if (stat.size < minSizeBytes) continue;

      final ext = p.extension(entity.path);
      final category = classifyFile(entity.path, activeRules);
      final pHash = await partialHash(entity);
      final fHash = await fullHash(entity);
      final dHash = mode == DedupMode.similarImages ? await computeImageDHash(entity) : null;

      bool isDup = false;
      String? dupOf;
      String? reason;

      if (mode == DedupMode.exactContent) {
        seenPartial.putIfAbsent(pHash, () => []).add(entity);
        final existing = seenFullHash[fHash];
        if (existing != null) {
          isDup = true;
          dupOf = existing;
          reason = 'SHA-256 exact match';
        } else {
          seenFullHash[fHash] = entity.path;
        }
      } else {
        if (dHash != null) {
          for (final entry in seenDHashes.entries) {
            final dist = hammingDistanceHex(dHash, entry.key);
            if (dist <= similarityThreshold) {
              isDup = true;
              dupOf = entry.value;
              reason = 'dHash distance=$dist';
              break;
            }
          }
          if (!isDup) {
            seenDHashes[dHash] = entity.path;
          }
        }
      }

      totalBytes += stat.size;
      categoryCounts[category] = (categoryCounts[category] ?? 0) + 1;
      if (isDup) {
        duplicateCount += 1;
        reclaimedBytes += stat.size;
      }
      count += 1;

      entries.add(FileEntry(
        path: entity.path,
        name: name,
        ext: ext,
        category: category,
        sizeBytes: stat.size,
        partialHash: pHash,
        fullHash: fHash,
        dHashHex: dHash,
        isDuplicate: isDup,
        duplicateOf: dupOf,
        similarityReason: reason,
      ));

      if (onProgress != null && count % 5 == 0) {
        onProgress(count, name);
      }
    }

    return ScanReport(
      rootPath: rootPath,
      mode: mode,
      totalFiles: entries.length,
      totalBytes: totalBytes,
      duplicateCount: duplicateCount,
      reclaimedBytes: reclaimedBytes,
      categoryCounts: categoryCounts,
      entries: entries,
    );
  }

  static List<MoveActionItem> buildDryRunPlan(
    ScanReport report,
    String destinationRoot, {
    bool skipDuplicates = true,
    bool quarantineDuplicates = false,
  }) {
    final plan = <MoveActionItem>[];
    for (final e in report.entries) {
      if (e.isDuplicate) {
        if (quarantineDuplicates) {
          final qDest = p.join(destinationRoot, '_Quarantine_Duplicates', e.name);
          plan.add(MoveActionItem(
            from: e.path,
            to: qDest,
            category: 'Quarantine',
            reason: e.similarityReason ?? 'Duplicate',
          ));
        } else if (skipDuplicates) {
          continue;
        }
      }
      final dest = p.join(destinationRoot, e.category, e.name);
      if (dest != e.path) {
        plan.add(MoveActionItem(
          from: e.path,
          to: dest,
          category: e.category,
          reason: 'Rule match',
        ));
      }
    }
    return plan;
  }

  static Future<UndoBatch> executePlan(
    List<MoveActionItem> plan, {
    required File undoJournalFile,
  }) async {
    final moves = >[];
    for (final item in plan) {
      final src = File(item.from);
      if (!await src.exists()) continue;
      final dst = File(item.to);
      await dst.parent.create(recursive: true);
      try {
        await src.rename(dst.path);
      } catch (_) {
        await src.copy(dst.path);
        await src.delete();
      }
      moves.add({'from': item.from, 'to': item.to});
    }

    final batch = UndoBatch(
      batchId: DateTime.now().millisecondsSinceEpoch.toString(),
      createdAtIso: DateTime.now().toIso8601String(),
      moves: moves,
    );

    final existing = await loadUndoJournal(undoJournalFile);
    existing.insert(0, batch);
    await undoJournalFile.parent.create(recursive: true);
    await undoJournalFile.writeAsString(
      const JsonEncoder.withIndent('  ').convert(existing.map((b) => b.toJson()).toList()),
    );
    return batch;
  }

  static Future<List<UndoBatch>> loadUndoJournal(File journalFile) async {
    if (!await journalFile.exists()) return [];
    try {
      final raw = jsonDecode(await journalFile.readAsString()) as List;
      return raw.map((e) => UndoBatch.fromJson(e as Map<String, dynamic>)).toList();
    } catch (_) {
      return [];
    }
  }

  static Future<int> undoBatch(UndoBatch batch, File journalFile) async {
    int restored = 0;
    for (final m in batch.moves.reversed) {
      final src = File(m['to']!);
      final dst = File(m['from']!);
      if (!await src.exists()) continue;
      await dst.parent.create(recursive: true);
      try {
        await src.rename(dst.path);
      } catch (_) {
        await src.copy(dst.path);
        await src.delete();
      }
      restored += 1;
    }
    final batches = await loadUndoJournal(journalFile);
    batches.removeWhere((b) => b.batchId == batch.batchId);
    await journalFile.writeAsString(
      const JsonEncoder.withIndent('  ').convert(batches.map((b) => b.toJson()).toList()),
    );
    return restored;
  }

  static String exportCsv(ScanReport report) {
    final sb = StringBuffer('name,category,size_bytes,is_duplicate,sha256,path\n');
    for (final e in report.entries) {
      sb.writeln(
        '"${e.name.replaceAll('"', '""')}","${e.category}",${e.sizeBytes},${e.isDuplicate},"${e.fullHash}","${e.path.replaceAll('"', '""')}"',
      );
    }
    return sb.toString();
  }

  static String exportHtmlReport(ScanReport report) {
    final rows = report.entries
        .map((e) =>
            '<tr><td>${e.name}</td><td>${e.category}</td><td>${e.sizeBytes}</td><td>${e.isDuplicate ? "YES" : "NO"}</td><td><code>${e.fullHash.substring(0, 12)}</code></td></tr>')
        .join('\n');
    return '''<!doctype html><html><head><meta charset="utf-8"><title>TidyBoxHub Report</title></head>
<body><h2>TidyBoxHub Report</h2><p>Total: ${report.totalFiles} | Duplicates: ${report.duplicateCount}</p>
<table border="1" cellspacing="0" cellpadding="6"><tr><th>Name</th><th>Category</th><th>Bytes</th><th>Dup</th><th>SHA-256</th></tr>$rows</table></body></html>''';
  }
}
