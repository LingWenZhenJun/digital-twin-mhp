import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:http/http.dart' as http;

class AdminScreen extends StatefulWidget {
  const AdminScreen({super.key});

  @override
  State<AdminScreen> createState() => _AdminScreenState();
}

class _AdminScreenState extends State<AdminScreen> {
  final String apiUrl = "http://localhost:8080/api/twin";

  String selectedTable = 'lines';
  final Map<String, String> tableNames = {
    'lines': 'Виробничі лінії', 'plans': 'Плани', 'items': 'Склади', 'store': 'Магазин'
  };

  final Map<String, Map<String, dynamic>> tableSchemas = {
    'lines': {'name': 'text', 'capacityPerHour': 'number', 'facilityLocation': 'text', 'currentStatus': ['ACTIVE', 'PAUSED']},
    'plans': {'productName': 'text', 'targetVolume': 'number', 'status': ['IN_PROGRESS', 'COMPLETED', 'DELAYED']},
    'items': {'productName': 'text', 'quantity': 'number'},
    'store': {'productName': 'text', 'currentQuantity': 'number', 'minRequired': 'number', 'maxCapacity': 'number'},
  };

  List<dynamic> tableData = [];
  List<dynamic> filteredData = [];
  Map<String, String> activeFilters = {};

  // Для сортування
  String? sortColumn;
  bool isAscending = true;

  @override
  void initState() {
    super.initState();
    loadTableData();
  }

  Future<void> loadTableData() async {
    try {
      final t = DateTime.now().millisecondsSinceEpoch;
      final res = await http.get(Uri.parse("$apiUrl/$selectedTable?_=$t"));
      if (res.statusCode == 200) {
        setState(() {
          tableData = json.decode(utf8.decode(res.bodyBytes));
          applyFiltersAndSort();
        });
      }
    } catch (e) {
      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text("Помилка БД: $e")));
    }
  }

  // Застосування фільтрів та сортування
  void applyFiltersAndSort() {
    setState(() {
      // 1. Фільтрація
      filteredData = tableData.where((item) {
        bool matches = true;
        activeFilters.forEach((key, filterValue) {
          if (filterValue.isNotEmpty) {
            final itemValue = item[key]?.toString().toLowerCase() ?? "";
            if (!itemValue.contains(filterValue.toLowerCase())) matches = false;
          }
        });
        return matches;
      }).toList();

      // 2. Сортування
      if (sortColumn != null) {
        filteredData.sort((a, b) {
          var valA = a[sortColumn];
          var valB = b[sortColumn];

          if (valA == null && valB == null) return 0;
          if (valA == null) return isAscending ? -1 : 1;
          if (valB == null) return isAscending ? 1 : -1;

          int comp;
          if (valA is num && valB is num) {
            comp = valA.compareTo(valB);
          } else {
            comp = valA.toString().compareTo(valB.toString());
          }
          return isAscending ? comp : -comp;
        });
      }
    });
  }

  // --- МЕТОД ВИДАЛЕННЯ ---
  Future<void> _deleteRecord(String id) async {
    bool confirm = await showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text("Підтвердження"),
        content: const Text("Ви впевнені, що хочете видалити цей запис безповоротно?"),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text("Скасувати")),
          ElevatedButton(
            style: ElevatedButton.styleFrom(backgroundColor: Colors.red),
            onPressed: () => Navigator.pop(ctx, true),
            child: const Text("Видалити", style: TextStyle(color: Colors.white)),
          ),
        ],
      ),
    ) ?? false;

    if (confirm) {
      try {
        final res = await http.delete(Uri.parse("$apiUrl/$selectedTable/$id"));
        if (res.statusCode >= 400) throw Exception("Помилка видалення: ${res.body}");
        loadTableData();
      } catch (e) {
        ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.toString()), backgroundColor: Colors.red));
      }
    }
  }

  void _showFilterDialog() {
    final schema = tableSchemas[selectedTable]!;
    showDialog(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text("Фільтрація даних"),
        content: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: schema.keys.map((key) => Padding(
              padding: const EdgeInsets.only(bottom: 8.0),
              child: TextField(
                decoration: InputDecoration(labelText: "Містить у $key", border: const OutlineInputBorder()),
                onChanged: (val) { activeFilters[key] = val; },
                controller: TextEditingController(text: activeFilters[key]),
              ),
            )).toList(),
          ),
        ),
        actions: [
          TextButton(
            onPressed: () { setState(() => activeFilters.clear()); applyFiltersAndSort(); Navigator.pop(context); },
            child: const Text("Скинути"),
          ),
          ElevatedButton(
            onPressed: () { applyFiltersAndSort(); Navigator.pop(context); },
            child: const Text("Застосувати"),
          )
        ],
      ),
    );
  }

  void _showAddEditForm({Map<String, dynamic>? existingItem}) {
    final isEditing = existingItem != null;
    final schema = tableSchemas[selectedTable]!;
    Map<String, dynamic> formValues = isEditing ? Map.from(existingItem) : {};

    if (!isEditing) {
      schema.forEach((key, type) => formValues[key] = (type is List) ? type.first : "");
    }

    // КЛЮЧ ФОРМИ ДЛЯ ВАЛІДАЦІЇ
    final _formKey = GlobalKey<FormState>();

    showDialog(
      context: context,
      builder: (context) => StatefulBuilder(
        builder: (context, setDialogState) => AlertDialog(
          title: Text(isEditing ? "Редагувати запис" : "Додати запис"),
          content: SingleChildScrollView(
            // ОБГОРТАЄМО У ВІДЖЕТ FORM
            child: Form(
              key: _formKey,
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: schema.entries.map((entry) {
                  final key = entry.key;
                  final type = entry.value;

                  if (type is List) {
                    return Padding(
                      padding: const EdgeInsets.only(bottom: 12.0),
                      child: DropdownButtonFormField<String>(
                        value: formValues[key]?.toString(),
                        decoration: InputDecoration(labelText: key, border: const OutlineInputBorder()),
                        items: type.map((val) => DropdownMenuItem(value: val.toString(), child: Text(val.toString()))).toList(),
                        onChanged: (val) => setDialogState(() => formValues[key] = val),
                      ),
                    );
                  }

                  return Padding(
                    padding: const EdgeInsets.only(bottom: 12.0),
                    child: TextFormField(
                      initialValue: formValues[key]?.toString(),
                      decoration: InputDecoration(labelText: key, border: const OutlineInputBorder()),
                      keyboardType: type == 'number' ? TextInputType.number : TextInputType.text,

                      // АЛГОРИТМ ВАЛІДАЦІЇ
                      validator: (value) {
                        if (value == null || value.trim().isEmpty) {
                          return "Поле не може бути порожнім!";
                        }
                        if (type == 'number') {
                          final parsed = double.tryParse(value);
                          if (parsed == null) return "Введіть коректне число!";
                          if (parsed < 0) return "Значення не може бути від'ємним!";
                        }
                        return null; // Помилок немає
                      },

                      // Зберігаємо значення тільки після успішної валідації
                      onSaved: (val) => formValues[key] = val,
                    ),
                  );
                }).toList(),
              ),
            ),
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(context), child: const Text("Скасувати")),
            ElevatedButton(
              onPressed: () async {
                // ПЕРЕВІРКА ВАЛІДАЦІЇ: Якщо є помилки, зупиняємось!
                if (!_formKey.currentState!.validate()) return;

                // Якщо все добре, зберігаємо дані з полів
                _formKey.currentState!.save();
                Navigator.pop(context);

                Map<String, dynamic> parsedBody = {};
                formValues.forEach((k, v) {
                  parsedBody[k] = (schema[k] == 'number') ? (double.tryParse(v.toString()) ?? 0) : v;
                });

                try {
                  http.Response res;
                  if (isEditing) {
                    res = await http.put(Uri.parse("$apiUrl/$selectedTable/${existingItem['id']}"),
                        headers: {"Content-Type": "application/json"}, body: json.encode(parsedBody));
                  } else {
                    res = await http.post(Uri.parse("$apiUrl/$selectedTable"),
                        headers: {"Content-Type": "application/json"}, body: json.encode(parsedBody));
                  }

                  if (res.statusCode >= 400) throw Exception("Помилка БД: ${res.body}");
                  loadTableData();

                } catch (e) {
                  ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.toString()), backgroundColor: Colors.red));
                }
              },
              child: const Text("Зберегти"),
            )
          ],
        ),
      ),
    );
  }


  @override
  Widget build(BuildContext context) {
    final schemaKeys = tableSchemas[selectedTable]!.keys.toList();

    return Scaffold(
      appBar: AppBar(
        title: const Text('БД: Панель Адміністратора'),
        backgroundColor: Colors.black87,
        foregroundColor: Colors.white,
      ),
      body: Column(
        children: [
          // ВЕРХНЯ ПАНЕЛЬ (Вибір, Фільтри, Оновлення)
          Container(
            padding: const EdgeInsets.all(12),
            color: Colors.blueGrey[50],
            child: Row(
              children: [
                DropdownButton<String>(
                  value: selectedTable,
                  items: tableNames.keys.map((k) => DropdownMenuItem(value: k, child: Text(tableNames[k]!, style: const TextStyle(fontWeight: FontWeight.bold)))).toList(),
                  onChanged: (v) {
                    setState(() { selectedTable = v!; activeFilters.clear(); sortColumn = null; });
                    loadTableData();
                  },
                ),
                const Spacer(),
                OutlinedButton.icon(onPressed: _showFilterDialog, icon: const Icon(Icons.filter_list), label: Text("Фільтри (${activeFilters.length})")),
                const SizedBox(width: 8),
                IconButton(icon: const Icon(Icons.refresh), onPressed: loadTableData),
              ],
            ),
          ),

          // ПАНЕЛЬ СОРТУВАННЯ
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
            color: Colors.white,
            child: Row(
              children: [
                const Text("Сортувати за: ", style: TextStyle(fontWeight: FontWeight.bold, color: Colors.grey)),
                const SizedBox(width: 8),
                DropdownButton<String>(
                  hint: const Text("Немає"),
                  value: sortColumn,
                  items: [
                    const DropdownMenuItem(value: null, child: Text("Немає (За ID)")),
                    ...schemaKeys.map((k) => DropdownMenuItem(value: k, child: Text(k)))
                  ],
                  onChanged: (val) {
                    setState(() => sortColumn = val);
                    applyFiltersAndSort();
                  },
                ),
                if (sortColumn != null) ...[
                  const Spacer(),
                  TextButton.icon(
                    onPressed: () {
                      setState(() => isAscending = !isAscending);
                      applyFiltersAndSort();
                    },
                    icon: Icon(isAscending ? Icons.arrow_upward : Icons.arrow_downward, size: 18),
                    label: Text(isAscending ? "Зростання" : "Спадання"),
                  )
                ]
              ],
            ),
          ),

          // СПИСОК ДАНИХ
          Expanded(
            child: ListView.builder(
              itemCount: filteredData.length,
              itemBuilder: (context, index) {
                final item = filteredData[index];
                String mainTitle = item['name'] ?? item['productName'] ?? 'Запис БД';

                List<String> visibleDetails = [];
                tableSchemas[selectedTable]!.keys.forEach((key) {
                  if (item.containsKey(key)) visibleDetails.add("$key: ${item[key]}");
                });

                return Card(
                  margin: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                  child: ExpansionTile(
                    leading: const Icon(Icons.storage, color: Colors.blueGrey),
                    title: Text(mainTitle, style: const TextStyle(fontWeight: FontWeight.bold)),
                    subtitle: Text(visibleDetails.join(" | "), style: const TextStyle(fontSize: 12)),
                    children: [
                      Container(
                        width: double.infinity,
                        padding: const EdgeInsets.all(16),
                        color: Colors.grey[100],
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text("ID: ${item['id']}", style: const TextStyle(color: Colors.grey, fontSize: 12)),
                            const SizedBox(height: 12),
                            Row(
                              mainAxisAlignment: MainAxisAlignment.end,
                              children: [
                                // КНОПКА ВИДАЛИТИ
                                OutlinedButton.icon(
                                  style: OutlinedButton.styleFrom(foregroundColor: Colors.red, side: const BorderSide(color: Colors.red)),
                                  onPressed: () => _deleteRecord(item['id']),
                                  icon: const Icon(Icons.delete),
                                  label: const Text("Видалити"),
                                ),
                                const SizedBox(width: 12),
                                // КНОПКА РЕДАГУВАТИ
                                ElevatedButton.icon(
                                  onPressed: () => _showAddEditForm(existingItem: item),
                                  icon: const Icon(Icons.edit, size: 18),
                                  label: const Text("Редагувати"),
                                ),
                              ],
                            )
                          ],
                        ),
                      )
                    ],
                  ),
                );
              },
            ),
          ),
        ],
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () => _showAddEditForm(),
        icon: const Icon(Icons.add),
        label: const Text("Додати запис"),
        backgroundColor: Colors.orange,
      ),
    );
  }
}