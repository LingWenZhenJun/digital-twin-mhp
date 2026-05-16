import 'dart:convert';
import 'dart:async';
import 'package:flutter/material.dart';
import 'package:http/http.dart' as http;
import 'package:intl/intl.dart';

import 'analytics_report_screen.dart';

class DashboardScreen extends StatefulWidget {
  const DashboardScreen({super.key});

  @override
  State<DashboardScreen> createState() => _DashboardScreenState();
}

class _DashboardScreenState extends State<DashboardScreen> {
  final String apiUrl = "http://localhost:8080/api/twin";
  // ДОДАНО 'events' ДО СПИСКУ ДАНИХ
  Map<String, List<dynamic>> appData = {'lines': [], 'reports': [], 'plans': [], 'items': [], 'store': [], 'events': []};
  Timer? _timer;

  @override
  void initState() {
    super.initState();
    fetchAllData();
    _timer = Timer.periodic(const Duration(seconds: 4), (t) => fetchAllData());
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  Future<void> fetchAllData() async {
    try {
      final t = DateTime.now().millisecondsSinceEpoch;
      // ОНОВЛЕНО: Тепер ми також завантажуємо 'events'
      for (var ep in ['events', 'lines', 'reports', 'plans', 'items', 'store']) {
        final res = await http.get(Uri.parse("$apiUrl/$ep?_=$t"));
        if (res.statusCode == 200) appData[ep] = json.decode(utf8.decode(res.bodyBytes)) as List? ?? [];
      }
      setState(() {});
    } catch (e) {
      debugPrint("Помилка API: $e");
    }
  }

  Future<void> sendCommand(String endpoint, {Map<String, dynamic>? body, bool isPost = true}) async {
    try {
      final uri = Uri.parse("$apiUrl/$endpoint");
      if (isPost) {
        await http.post(uri, headers: {"Content-Type": "application/json"}, body: body != null ? json.encode(body) : null);
      } else {
        await http.put(uri, headers: {"Content-Type": "application/json"}, body: json.encode(body));
      }
      fetchAllData();
    } catch (e) {
      debugPrint("Помилка команди: $e");
    }
  }

  @override
  Widget build(BuildContext context) {
    return DefaultTabController(
      length: 5, // ТЕПЕР 5 ВКЛАДОК
      child: Scaffold(
        appBar: AppBar(
          title: const Text('МХП: Цифровий Двійник'),
          backgroundColor: Colors.blueGrey[900],
          foregroundColor: Colors.white,
          actions: [
            ElevatedButton.icon(
              onPressed: () => Navigator.push(context, MaterialPageRoute(builder: (context) => const AnalyticsReportScreen())),
              icon: const Icon(Icons.pie_chart, color: Colors.blueGrey),
              label: const Text("Модуль Звітності", style: TextStyle(color: Colors.blueGrey)),
              style: ElevatedButton.styleFrom(backgroundColor: Colors.white),
            ),
            const SizedBox(width: 8),
            ElevatedButton.icon(
              onPressed: () => Navigator.pushNamed(context, '/admin'),
              icon: const Icon(Icons.settings, color: Colors.blueGrey),
              label: const Text("БД", style: TextStyle(color: Colors.blueGrey)),
              style: ElevatedButton.styleFrom(backgroundColor: Colors.white),
            ),
            const SizedBox(width: 16),
          ],
          bottom: const TabBar(
            isScrollable: true,
            labelColor: Colors.white,
            indicatorColor: Colors.orange,
            tabs: [
              Tab(icon: Icon(Icons.dashboard), text: "Головна (Події)"), // НОВА ВКЛАДКА
              Tab(icon: Icon(Icons.precision_manufacturing), text: "Виробництво"),
              Tab(icon: Icon(Icons.analytics), text: "Аналітика"),
              Tab(icon: Icon(Icons.warehouse), text: "Склади"),
              Tab(icon: Icon(Icons.storefront), text: "Магазин"),
            ],
          ),
        ),
        body: TabBarView(
          children: [
            _buildHomeTab(), // ВІДЖЕТ ГОЛОВНОЇ ВКЛАДКИ
            _buildProductionTab(),
            _buildAnalyticsTab(),
            _buildWarehouseTab(),
            _buildStoreTab(),
          ],
        ),
      ),
    );
  }

  // =======================================================
  // НОВА ГОЛОВНА ВКЛАДКА (СТРІЧКА ПОДІЙ)
  // =======================================================
  Widget _buildHomeTab() {
    final events = appData['events']!;
    if (events.isEmpty) {
      return const Center(child: Text("Стрічка подій порожня. Система очікує нових даних.", style: TextStyle(fontSize: 16, color: Colors.grey)));
    }

    return ListView.builder(
      padding: const EdgeInsets.all(12),
      itemCount: events.length,
      itemBuilder: (context, i) {
        final ev = events[i];

        // Визначаємо колір та іконку залежно від типу події
        Color iconColor = Colors.blue;
        IconData iconData = Icons.info;

        if (ev['eventType'] == 'WARNING') { iconColor = Colors.orange; iconData = Icons.warning; }
        else if (ev['eventType'] == 'SUCCESS') { iconColor = Colors.green; iconData = Icons.check_circle; }
        else if (ev['eventType'] == 'ERROR') { iconColor = Colors.red; iconData = Icons.error; }

        // Форматуємо дату
        String formattedTime = "";
        if (ev['timestamp'] != null) {
          final dt = DateTime.parse(ev['timestamp']);
          formattedTime = DateFormat('dd.MM.yyyy HH:mm:ss').format(dt);
        }

        return Card(
          elevation: 2,
          margin: const EdgeInsets.only(bottom: 10),
          child: ListTile(
            leading: CircleAvatar(
              backgroundColor: iconColor.withOpacity(0.2),
              child: Icon(iconData, color: iconColor),
            ),
            title: Text(ev['message'] ?? '', style: const TextStyle(fontWeight: FontWeight.bold)),
            subtitle: Text(formattedTime, style: const TextStyle(color: Colors.grey, fontSize: 12)),
            trailing: Chip(
              label: Text(ev['eventType'] ?? 'INFO', style: const TextStyle(fontSize: 10, color: Colors.white)),
              backgroundColor: iconColor,
            ),
          ),
        );
      },
    );
  }

  // (Решта методів _buildProductionTab, _buildAnalyticsTab, _buildWarehouseTab, _buildStoreTab залишаються без змін)
  Widget _buildProductionTab() {
    final lines = appData['lines']!;
    return ListView.builder(
      itemCount: lines.length,
      itemBuilder: (context, i) {
        final line = lines[i];
        final isActive = line['currentStatus'] == 'ACTIVE';
        return Card(
          margin: const EdgeInsets.all(8),
          child: ListTile(
            leading: Icon(Icons.precision_manufacturing, color: isActive ? Colors.green : Colors.red, size: 36),
            title: Text(line['name'] ?? 'Лінія', style: const TextStyle(fontWeight: FontWeight.bold)),
            subtitle: Text('Статус: ${line['currentStatus']} | Потужність: ${line['capacityPerHour']}'),
            trailing: Switch(value: isActive, activeColor: Colors.green, onChanged: (v) => sendCommand("lines/${line['id']}/toggle")),
          ),
        );
      },
    );
  }

  Widget _buildAnalyticsTab() {
    return Center(child: Text("Всього планів: ${appData['plans']!.length}\nВсього звітів: ${appData['reports']!.length}", style: const TextStyle(fontSize: 20)));
  }

  Widget _buildWarehouseTab() {
    final items = appData['items']!;

    if (items.isEmpty) {
      return const Center(child: Text("Дані про склади відсутні", style: TextStyle(fontSize: 18, color: Colors.grey)));
    }

    return ListView.builder(
      itemCount: items.length,
      itemBuilder: (context, i) {
        // Безпечне отримання кількості (навіть якщо прийде null або int замість double)
        final double qty = double.tryParse(items[i]['quantity']?.toString() ?? '0') ?? 0.0;
        final double maxQty = 1000.0;

        // .clamp гарантує, що смуга не вийде за межі екрану, якщо кількість > 1000
        final double percent = (qty / maxQty).clamp(0.0, 1.0);
        final Color progressColor = percent >= 1.0 ? Colors.red : Colors.blue;

        return Card(
          margin: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
          child: Padding(
            padding: const EdgeInsets.all(12.0),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    const Icon(Icons.warehouse, color: Colors.blueGrey, size: 30),
                    const SizedBox(width: 12),
                    Expanded(
                      child: Text(
                          items[i]['productName'] ?? 'Складська позиція',
                          style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold)
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 12),
                Text(
                  'Заповненість: ${qty.toStringAsFixed(1)} / ${maxQty.toStringAsFixed(0)} кг',
                  style: TextStyle(
                      fontSize: 14,
                      fontWeight: FontWeight.bold,
                      color: progressColor
                  ),
                ),
                const SizedBox(height: 8),
                ClipRRect(
                  borderRadius: BorderRadius.circular(8),
                  child: LinearProgressIndicator(
                    value: percent,
                    minHeight: 15,
                    backgroundColor: Colors.grey[300],
                    color: progressColor,
                  ),
                ),
              ],
            ),
          ),
        );
      },
    );
  }
  Widget _buildStoreTab() {
    final store = appData['store']!;
    return ListView.builder(
      itemCount: store.length,
      itemBuilder: (context, i) => Card(
        child: ListTile(
          title: Text("🛍️ ${store[i]['productName']}", style: const TextStyle(fontWeight: FontWeight.bold)),
          subtitle: Text("Залишок: ${store[i]['currentQuantity']} кг"),
        ),
      ),
    );
  }
}