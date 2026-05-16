import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:http/http.dart' as http;
import 'package:fl_chart/fl_chart.dart';
import 'package:intl/intl.dart';


import 'dart:html' as html;

class AnalyticsReportScreen extends StatefulWidget {
  const AnalyticsReportScreen({super.key});

  @override
  State<AnalyticsReportScreen> createState() => _AnalyticsReportScreenState();
}

class _AnalyticsReportScreenState extends State<AnalyticsReportScreen> {
  final String apiUrl = "http://localhost:8080/api/twin";

  Map<String, dynamic>? dashboardData;
  List<dynamic> machinePerformance = []; // Змінна для нової таблиці
  bool isLoading = true;

  DateTime startDate = DateTime.now().subtract(const Duration(days: 7));
  DateTime endDate = DateTime.now();

  @override
  void initState() {
    super.initState();
    _fetchAnalytics();
  }

  Future<void> _fetchAnalytics() async {
    setState(() => isLoading = true);
    try {
      final t = DateTime.now().millisecondsSinceEpoch;
      final dashRes = await http.get(Uri.parse("$apiUrl/analytics/dashboard?_=$t"));

      if (dashRes.statusCode == 200) {
        setState(() {
          dashboardData = json.decode(utf8.decode(dashRes.bodyBytes));
          // Завантажуємо нову статистику продуктивності машин
          machinePerformance = dashboardData!['machinePerformance'] ?? [];
        });
      }
    } catch (e) {
      debugPrint("Помилка: $e");
    } finally {
      setState(() => isLoading = false);
    }
  }

  // =======================================================
  // ЛОГІКА ВИВАНТАЖЕННЯ В EXCEL (CSV)
  // =======================================================
  // =======================================================
  // ЛОГІКА ВИВАНТАЖЕННЯ В EXCEL (Власний надійний генератор)
  // =======================================================
  void _exportToExcel() {
    if (machinePerformance.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text("Немає даних для експорту")));
      return;
    }

    // 1. Формуємо рядки
    List<List<dynamic>> rows = [];
    rows.add(["Обладнання", "Виготовлена продукція", "Об'єм (кг)", "Витрачений час", "Статус виконання"]);

    for (var record in machinePerformance) {
      rows.add([
        record['machineName'] ?? '',
        record['productName'] ?? '',
        record['volume'] ?? 0,
        record['timeSpent'] ?? '',
        record['status'] ?? '',
      ]);
    }

    // 2. КОНВЕРТАЦІЯ В CSV (Нативний Dart)
    String csvData = rows.map((row) {
      return row.map((cell) {
        // Екрануємо лапки всередині тексту і обгортаємо кожну клітинку,
        // щоб коми в тексті не ламали таблицю Excel
        String cellStr = cell.toString().replaceAll('"', '""');
        return '"$cellStr"';
      }).join(','); // Розділяємо клітинки комою
    }).join('\r\n'); // Розділяємо рядки (формат Windows/Excel)

    // 3. Формуємо файл з підтримкою кирилиці (BOM)
    final bom = '\uFEFF';
    final bytes = utf8.encode('$bom$csvData');

    // 4. Тригеримо завантаження в Chrome
    final blob = html.Blob([bytes], 'text/csv;charset=utf-8');
    final url = html.Url.createObjectUrlFromBlob(blob);
    final anchor = html.AnchorElement(href: url)
      ..setAttribute("download", "machine_performance_report.csv")
      ..click();
    html.Url.revokeObjectUrl(url);

    ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text("Звіт успішно завантажено!"), backgroundColor: Colors.green)
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Модуль Звітності'),
        backgroundColor: Colors.blueGrey[900],
        foregroundColor: Colors.white,
      ),
      body: isLoading
          ? const Center(child: CircularProgressIndicator())
          : SingleChildScrollView(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            // ВІЗУАЛІЗАЦІЯ (Графіки)
            Row(
              children: [
                Expanded(
                  child: Card(
                    child: Padding(
                      padding: const EdgeInsets.all(16.0),
                      child: Column(
                        children: [
                          const Text("Стан обладнання", style: TextStyle(fontWeight: FontWeight.bold)),
                          const SizedBox(height: 20),
                          SizedBox(height: 150, child: PieChart(PieChartData(sections: _buildEquipmentChart()))),
                        ],
                      ),
                    ),
                  ),
                ),
                const SizedBox(width: 20),
                Expanded(
                  child: Card(
                    child: Padding(
                      padding: const EdgeInsets.all(16.0),
                      child: Column(
                        children: [
                          const Text("Виконання планів", style: TextStyle(fontWeight: FontWeight.bold)),
                          const SizedBox(height: 20),
                          SizedBox(height: 150, child: BarChart(BarChartData(barGroups: _buildPlansChart()))),
                        ],
                      ),
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 30),

            // ТАБЛИЦЯ ПРОДУКТИВНОСТІ ОБЛАДНАННЯ З КНОПКОЮ ЕКСПОРТУ
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                const Text("Детальний звіт по роботі обладнання", style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
                ElevatedButton.icon(
                  onPressed: _exportToExcel, // ВИКЛИК ЕКСПОРТУ
                  icon: const Icon(Icons.download, color: Colors.white),
                  label: const Text("Вивантажити в Excel", style: TextStyle(color: Colors.white)),
                  style: ElevatedButton.styleFrom(backgroundColor: Colors.green[700]),
                )
              ],
            ),
            const SizedBox(height: 10),

            Container(
              width: double.infinity,
              decoration: BoxDecoration(color: Colors.white, border: Border.all(color: Colors.grey.shade300)),
              child: DataTable(
                headingRowColor: MaterialStateProperty.all(Colors.blueGrey[50]),
                columns: const [
                  DataColumn(label: Text('Машина / Лінія', style: TextStyle(fontWeight: FontWeight.bold))),
                  DataColumn(label: Text('Продукція', style: TextStyle(fontWeight: FontWeight.bold))),
                  DataColumn(label: Text('Об\'єм (кг)', style: TextStyle(fontWeight: FontWeight.bold))),
                  DataColumn(label: Text('Витрачений час', style: TextStyle(fontWeight: FontWeight.bold))),
                  DataColumn(label: Text('Статус', style: TextStyle(fontWeight: FontWeight.bold))),
                ],
                rows: machinePerformance.map((record) {
                  return DataRow(cells: [
                    DataCell(Text(record['machineName'] ?? '')),
                    DataCell(Text(record['productName'] ?? '')),
                    DataCell(Text(record['volume'].toString())),
                    DataCell(Text(record['timeSpent'] ?? '')),
                    DataCell(
                        Chip(
                          label: Text(record['status'] ?? '', style: const TextStyle(fontSize: 11, color: Colors.white)),
                          backgroundColor: record['status'] == 'COMPLETED' ? Colors.green : Colors.orange,
                        )
                    ),
                  ]);
                }).toList(),
              ),
            ),
          ],
        ),
      ),
    );
  }

  // (Методи для малювання графіків залишаються з попереднього кроку)
  List<PieChartSectionData> _buildEquipmentChart() {
    if (dashboardData == null) return [];
    double active = (dashboardData!['equipment']['ACTIVE'] ?? 0).toDouble();
    double paused = (dashboardData!['equipment']['PAUSED'] ?? 0).toDouble();
    double total = active + paused;
    if (total == 0) total = 1;

    return [
      PieChartSectionData(color: Colors.green, value: active, title: '${((active / total) * 100).toStringAsFixed(0)}%', radius: 50),
      PieChartSectionData(color: Colors.red, value: paused, title: '${((paused / total) * 100).toStringAsFixed(0)}%', radius: 50),
    ];
  }

  List<BarChartGroupData> _buildPlansChart() {
    if (dashboardData == null) return [];
    double completed = (dashboardData!['plans']['COMPLETED'] ?? 0).toDouble();
    double inProgress = (dashboardData!['plans']['IN_PROGRESS'] ?? 0).toDouble();

    return [
      BarChartGroupData(x: 0, barRods: [BarChartRodData(toY: completed, color: Colors.blue, width: 20)]),
      BarChartGroupData(x: 1, barRods: [BarChartRodData(toY: inProgress, color: Colors.orange, width: 20)]),
    ];
  }
}