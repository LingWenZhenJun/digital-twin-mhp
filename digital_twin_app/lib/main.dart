import 'package:flutter/material.dart';
import 'screens/dashboard_screen.dart';
import 'screens/admin_screen.dart';

void main() {
  runApp(const DigitalTwinApp());
}

class DigitalTwinApp extends StatelessWidget {
  const DigitalTwinApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Digital Twin MHP',
      theme: ThemeData(primarySwatch: Colors.blue, scaffoldBackgroundColor: Colors.grey[100]),
      initialRoute: '/',
      routes: {
        '/': (context) => const DashboardScreen(),
        '/admin': (context) => const AdminScreen(),
      },
    );
  }
}