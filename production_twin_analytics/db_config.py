from sqlalchemy import create_engine, text
import pandas as pd

# Підключення до вашої локальної PostgreSQL
DB_URL = 'postgresql+psycopg2://postgres:skler0z@localhost:5432/digital_twin_db'
engine = create_engine(DB_URL)

def get_table_data(table_name):
    """Зчитує всю таблицю в зручний формат Pandas DataFrame"""
    try:
        return pd.read_sql_table(table_name, engine)
    except Exception as e:
        # Спроба зчитати в однині, якщо Hibernate назвав таблицю без 's'
        try:
            return pd.read_sql_table(table_name[:-1], engine)
        except:
            return pd.DataFrame()

def execute_query(query, params=None):
    """Безпечне виконання SQL-запитів для оновлення даних"""
    with engine.begin() as conn:
        conn.execute(text(query), params or {})