import requests
import time
from datetime import datetime

API_URL = "http://localhost:8080/api/twin"


def log(message):
    current_time = datetime.now().strftime("%H:%M:%S")
    print(f"[{current_time}] {message}")


def get_free_lines():
    response = requests.get(f"{API_URL}/lines")
    return [line for line in response.json() if
            line['currentStatus'] == 'PAUSED'] if response.status_code == 200 else []


def autonomous_planning_cycle():
    log("🤖 РОЗУМНА АНАЛІТИЧНА СИСТЕМА ПУЩЕНА. Контроль повного циклу...")

    while True:
        try:
            # =================================================================
            # ФАЗА 1: ЗАВЕРШЕННЯ ВИРОБНИЦТВА (Конвеєр -> Склад)
            # =================================================================
            plans = requests.get(f"{API_URL}/plans").json()
            active_plans = [p for p in plans if p['status'] == 'IN_PROGRESS']

            for plan in active_plans:
                # В реальності тут ми б чекали кілька годин. Для симуляції завершуємо одразу.
                log(f"🏭 ВИРОБНИЦТВО: План '{plan['productName']}' ({plan['targetVolume']} кг) виконано! Переміщуємо на Склад.")
                requests.post(f"{API_URL}/plans/{plan['id']}/complete")
                time.sleep(1)  # Пауза для імітації процесу

            # =================================================================
            # ФАЗА 2: ЛОГІСТИКА ТА ПЛАНУВАННЯ (Склад -> Магазин -> Конвеєр)
            # =================================================================
            warehouse_items = requests.get(f"{API_URL}/items").json()
            store_items = requests.get(f"{API_URL}/store").json()

            for s_item in store_items:
                current_store = s_item['currentQuantity']
                min_req = s_item['minRequired']
                max_cap = s_item['maxCapacity']
                prod_name = s_item['productName']

                # Якщо у фірмовому магазині дефіцит:
                if current_store < min_req:
                    deficit_amount = max_cap - current_store

                    # 1. Шукаємо товар на складі
                    w_item = next((i for i in warehouse_items if i['productName'] == prod_name), None)

                    if w_item and w_item['quantity'] > 0:
                        # Товар є на складі! Відвантажуємо в магазин.
                        amount_to_ship = min(deficit_amount, w_item['quantity'])
                        log(f"🚚 ЛОГІСТИКА: Відвантажуємо {amount_to_ship} кг '{prod_name}' зі Складу в Магазин.")
                        requests.post(f"{API_URL}/store/ship?productName={prod_name}&amount={amount_to_ship}")
                        time.sleep(1)

                    else:
                        # 2. Товару немає ні в магазині, ні на складі! Треба виробляти.
                        log(f"⚠️ КРИТИЧНИЙ ДЕФІЦИТ: '{prod_name}' відсутній на складах. Ініціалізація нового виробництва...")
                        free_lines = get_free_lines()

                        if free_lines:
                            chosen_line = free_lines[0]
                            log(f"⚙️ Вмикаю лінію '{chosen_line['name']}' для виробництва {deficit_amount} кг.")

                            # Вмикаємо лінію і створюємо план
                            requests.post(f"{API_URL}/lines/{chosen_line['id']}/toggle")
                            requests.post(f"{API_URL}/lines/{chosen_line['id']}/plans", json={
                                "productName": prod_name,
                                "targetVolume": deficit_amount
                            })
                            time.sleep(2)
                        else:
                            log(f"🛑 ЗАВОД ПЕРЕВАНТАЖЕНО: Немає вільних ліній для '{prod_name}'!")

        except Exception as e:
            log(f"❌ Помилка алгоритму: {e}")

        # Цикл повторюється кожні 8 секунд
        time.sleep(8)


if __name__ == "__main__":
    autonomous_planning_cycle()