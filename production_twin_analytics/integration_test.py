import pandas as pd
from sqlalchemy import create_engine
import requests

# =======================================================
# 1. ПІДКЛЮЧЕННЯ ДО БАЗИ ДАНИХ (Для аналізу великих даних)
# =======================================================
# Формат: postgresql+psycopg2://КОРИСТУВАЧ:ПАРОЛЬ@localhost:5432/НАЗВА_БАЗИ
DB_URL = 'postgresql+psycopg2://postgres:skler0z@localhost:5432/digital_twin_db'
engine = create_engine(DB_URL)


def fetch_data_for_analysis():
    print("📊 [БД] Підключення до PostgreSQL...")
    try:
        # Завантажуємо таблицю ліній прямо у Pandas DataFrame (ідеально для машинного навчання)
        df_lines = pd.read_sql_table('production_lines', engine)
        print(f"✅ Успішно! Знайдено виробничих ліній: {len(df_lines)}")

        # Виводимо красиву таблицю в консоль
        print("\nПоточний стан обладнання:")
        print(df_lines[['id', 'name', 'current_status', 'capacity_per_hour']])
        return df_lines
    except Exception as e:
        print(f"❌ Помилка БД: {e}")
        return None


# =======================================================
# 2. ПІДКЛЮЧЕННЯ ДО REST API (Для керування системою)
# =======================================================
API_URL = "http://localhost:8080/api/twin"


def check_api_connection():
    print("\n🌐 [API] Перевірка зв'язку з сервером Spring Boot...")
    try:
        response = requests.get(f"{API_URL}/store")
        if response.status_code == 200:
            store_items = response.json()
            print(f"✅ Успішно! Товарів у фірмовому магазині: {len(store_items)}")
            for item in store_items:
                print(f" - {item['productName']}: {item['currentQuantity']} кг")
        else:
            print(f"❌ Помилка API. Код відповіді: {response.status_code}")
    except Exception as e:
        print(f"❌ Помилка підключення до API: {e}")


# =======================================================
# ГОЛОВНИЙ БЛОК ВИКОНАННЯ
# =======================================================
if __name__ == "__main__":
    print("=== Ініціалізація Аналітичного Модуля ===\n")

    # 1. Читаємо "сирі" дані з БД
    fetch_data_for_analysis()

    # 2. Спілкуємося з працюючим сервером
    check_api_connection()