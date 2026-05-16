import time
import os
from datetime import datetime
from db_config import get_table_data
from ai_logic import simulate_sales, simulate_production_machinery, process_supply_chain_logic


def clear_console():
    os.system('cls' if os.name == 'nt' else 'clear')


def print_dashboard(df_lines, df_store, df_warehouse, logs):
    clear_console()
    print("=" * 68)
    print(f" МХП: ЦИФРОВИЙ ДВІЙНИК | ПОВНИЙ АВТОНОМНИЙ КОНТУР PYTHON | {datetime.now().strftime('%H:%M:%S')}")
    print("=" * 68)

    print("\n🏭 СТАТУС ОБЛАДНАННЯ (production_lines):")
    if not df_lines.empty:
        for _, line in df_lines.iterrows():
            status_icon = "🟢 ПРАЦЮЄ" if line['current_status'] == 'ACTIVE' else "🔴 ЗУПИНЕНО"
            print(f"  - {line['name']}: {status_icon}")

    print("\n📦 ЦЕНТРАЛЬНИЙ СКЛАД (inventory_items):")
    if not df_warehouse.empty:
        for _, w in df_warehouse.iterrows():
            qty = float(w['quantity'] or 0)
            print(f"  - {w['product_name']}: {qty:.1f} кг / 1000.0 кг")

    print("\n🛍️ ФІРМОВИЙ МАГАЗИН (store_items):")
    if not df_store.empty:
        for _, item in df_store.iterrows():
            qty = int(item['current_quantity'] or 0)
            indicator = "█" * int(qty / 10)
            print(f"  - {item['product_name']}: {qty} кг | {indicator}")

    print("\n🧠 ЖУРНАЛ СИСТЕМНОЇ АВТОМАТИЗАЦІЇ:")
    for log in logs[-5:]:
        print(f"  > {log}")
    print("-" * 68)


def main_loop():
    print("Запуск повного автономного контуру управління...")
    time.sleep(2)

    while True:
        try:
            # 1. Читаємо поточний стан об'єктів з PostgreSQL
            df_lines = get_table_data('production_lines')
            df_store = get_table_data('store_items')
            df_warehouse = get_table_data('inventory_items')

            # 2. СИМУЛЯЦІЯ: Зменшуємо запаси магазину (продажі)
            simulate_sales(df_store)

            # 3. СИМУЛЯЦІЯ: Збільшуємо запаси складу (виробництво активних ліній)
            simulate_production_machinery(df_lines, df_warehouse)

            # 4. Перечитаємо дані після симуляції, щоб прийняти точні рішення
            df_store_updated = get_table_data('store_items')
            df_warehouse_updated = get_table_data('inventory_items')

            # 5. ІНТЕЛЕКТ: Аналізуємо пороги, возимо логістику, вмикаємо/вимикаємо лінії
            action_logs = process_supply_chain_logic(df_store_updated, df_warehouse_updated, df_lines)

            # 6. Оновлюємо консольний диспетчерський екран
            print_dashboard(df_lines, df_store_updated, df_warehouse_updated, action_logs)

        except Exception as e:
            print(f"\n❌ Критична помилка в циклі автоматизації: {e}")

        time.sleep(4)  # Тактова частота роботи двійника — 4 секунди


if __name__ == "__main__":
    main_loop()