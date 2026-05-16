import random
from db_config import execute_query


def db_log(event_type, message):
    """Записує подію в базу даних для відображення на Головній вкладці у Flutter"""
    try:
        query = """
        INSERT INTO system_events (id, timestamp, event_type, message) 
        VALUES (gen_random_uuid(), NOW(), :type, :msg)
        """
        execute_query(query, {"type": event_type, "msg": message})
    except Exception as e:
        print(f"Помилка запису логу в БД: {e}")


def simulate_sales(df_store):
    """КОНТУР СИМУЛЯЦІЇ: Покупки клієнтів у фірмовому магазині"""
    if df_store.empty: return
    for _, item in df_store.iterrows():
        if item['current_quantity'] > 0:
            sold_qty = random.randint(4, 12)  # Клієнти купують товар
            new_qty = max(0, item['current_quantity'] - sold_qty)
            execute_query(
                "UPDATE store_items SET current_quantity = :qty WHERE id = :id",
                {"qty": new_qty, "id": item['id']}
            )


def simulate_production_machinery(df_lines, df_warehouse):
    """КОНТУР СИМУЛЯЦІЇ: Робота обладнання (Те, що раніше робила Java)"""
    if df_lines.empty or df_warehouse.empty: return

    # Рахуємо кількість активних ліній
    active_lines = df_lines[df_lines['current_status'] == 'ACTIVE']
    if active_lines.empty: return

    # Розраховуємо об'єм виробництва (по 50 кг за цикл від кожної активної лінії)
    total_produced = len(active_lines) * 50.0
    # Рівномірно розподіляємо вироблене між усіма складськими позиціями
    produced_per_item = total_produced / len(df_warehouse)

    for _, w_item in df_warehouse.iterrows():
        curr_qty = float(w_item['quantity'] or 0)
        new_qty = curr_qty + produced_per_item

        # Обмежуємо жорстким лімітом складу в 1000 кг
        if new_qty > 1000.0:
            new_qty = 1000.0

        execute_query(
            "UPDATE inventory_items SET quantity = :qty WHERE id = :id",
            {"qty": new_qty, "id": w_item['id']}
        )


def process_supply_chain_logic(df_store, df_warehouse, df_lines):
    """ІНТЕЛЕКТУАЛЬНИЙ КОНТУР: Керування поставками та тригерами безпеки"""
    logs = []
    if df_store.empty or df_warehouse.empty: return ["Очікування даних таблиць..."]

    # 1. КЕРУВАННЯ ЛОГІСТИКОЮ (Склад -> Магазин)
    for _, s_item in df_store.iterrows():
        name = s_item['product_name']
        curr_store = s_item['current_quantity']
        min_store = s_item['min_required']
        max_store = s_item['max_capacity']

        # Шукаємо сировину для цього магазину на складі
        w_item = df_warehouse[df_warehouse['product_name'] == name]
        if w_item.empty and not df_warehouse.empty:
            w_item = df_warehouse.iloc[[0]]  # Захисний бекап, якщо назви не збігаються

        curr_wh = float(w_item.iloc[0]['quantity'] or 0)
        w_id = w_item.iloc[0]['id'] if not w_item.empty else None

        # Якщо в магазині виявлено дефіцит
        if curr_store <= (min_store + 10):
            db_log("WARNING", f"Магазин: Загроза дефіциту '{name}' ({curr_store} кг).")
            logs.append(f"⚠️ Магазин: Загроза дефіциту '{name}' ({curr_store} кг).")

            if curr_wh > 0 and w_id:
                needed = max_store - curr_store
                ship_qty = min(needed, curr_wh)

                execute_query("UPDATE store_items SET current_quantity = current_quantity + :q WHERE id = :id",
                              {"q": int(ship_qty), "id": s_item['id']})
                execute_query("UPDATE inventory_items SET quantity = quantity - :q WHERE id = :id",
                              {"q": int(ship_qty), "id": w_id})

                db_log("SUCCESS", f"Логістика: Відвантажено {int(ship_qty)} кг зі складу в магазин.")
                logs.append(f"   🚚 ЛОГІСТИКА: Відвезено {int(ship_qty)} кг.")
            else:
                db_log("ERROR", f"Логістика: Склад порожній! Неможливо поповнити вітрину '{name}'.")
                logs.append(f"   ❌ ЛОГІСТИКА: Склад абсолютно порожній!")

    # 2. КЕРУВАННЯ АВТОМАТИЗАЦІЄЮ ОБЛАДНАННЯ (Ввімкнення / Зупинка ліній)
    for _, w_item in df_warehouse.iterrows():
        name = w_item['product_name']
        curr_wh = float(w_item['quantity'] or 0)

        # ПРЕДИКТИВНИЙ ЗАПУСК: Склад виснажується (менше 150 кг) -> вмикаємо лінії
        if curr_wh < 150:
            free_lines = df_lines[df_lines['current_status'] == 'PAUSED']
            if not free_lines.empty:
                chosen_line = free_lines.iloc[0]
                execute_query("UPDATE production_lines SET current_status = 'ACTIVE' WHERE id = :id",
                              {"id": chosen_line['id']})

                db_log("INFO",
                       f"Аналітика: Склад '{name}' виснажується ({int(curr_wh)} кг). Запуск лінії '{chosen_line['name']}'.")
                logs.append(f"   🏭 АВТОМАТИКА: Увімкнено лінію '{chosen_line['name']}'.")

        # АВТОМАТИЧНА ЗУПИНКА ПРИ ПЕРЕПОВНЕННІ: Склад заповнений (>= 1000 кг) -> вимикаємо лінії
        elif curr_wh >= 1000.0:
            active_lines = df_lines[df_lines['current_status'] == 'ACTIVE']
            if not active_lines.empty:
                for _, line in active_lines.iterrows():
                    execute_query("UPDATE production_lines SET current_status = 'PAUSED' WHERE id = :id",
                                  {"id": line['id']})

                    db_log("WARNING",
                           f"Автоматика: Склад '{name}' заповнено повністю (1000 кг). Лінію '{line['name']}' зупинено.")
                    logs.append(f"   🛑 АВТОМАТИКА: Склад повний. Зупинено '{line['name']}'.")

    return logs