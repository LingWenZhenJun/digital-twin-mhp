-- Додаємо розширення для генерації UUID
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- 1. Довідник продукції (наприклад: Куряче філе, Зерно, Комбікорм)
CREATE TABLE products (
                          id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
                          sku VARCHAR(50) UNIQUE NOT NULL,
                          name VARCHAR(255) NOT NULL,
                          category VARCHAR(100),
                          unit_of_measure VARCHAR(20) NOT NULL, -- кг, тонни, шт
                          created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Виробничі лінії та потужності
CREATE TABLE production_lines (
                                  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
                                  name VARCHAR(255) NOT NULL,
                                  facility_location VARCHAR(255) NOT NULL,
                                  capacity_per_hour NUMERIC(10, 2) NOT NULL, -- Максимальна потужність
                                  current_status VARCHAR(50) DEFAULT 'ACTIVE', -- ACTIVE, PAUSED, MAINTENANCE, OFFLINE
                                  last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 3. Історія продажів (для аналітики та ML)
CREATE TABLE sales_history (
                               id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
                               product_id UUID REFERENCES products(id) ON DELETE CASCADE,
                               sale_date DATE NOT NULL,
                               region VARCHAR(100) NOT NULL,
                               volume NUMERIC(15, 2) NOT NULL, -- Проданий об'єм
                               revenue NUMERIC(15, 2), -- Виручка
                               created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 4. Плани виробництва (TO-BE та поточні замовлення)
CREATE TABLE production_plans (
                                  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
                                  product_id UUID REFERENCES products(id),
                                  line_id UUID REFERENCES production_lines(id),
                                  planned_start TIMESTAMP NOT NULL,
                                  planned_end TIMESTAMP NOT NULL,
                                  target_volume NUMERIC(15, 2) NOT NULL,
                                  status VARCHAR(50) DEFAULT 'DRAFT', -- DRAFT, APPROVED, IN_PROGRESS, COMPLETED, CANCELLED
                                  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 5. Сировина та склади (для мінімізації втрат)
CREATE TABLE inventory (
                           id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
                           product_id UUID REFERENCES products(id),
                           warehouse_location VARCHAR(255) NOT NULL,
                           current_stock NUMERIC(15, 2) NOT NULL,
                           optimal_temperature NUMERIC(5, 2), -- Важливо для м'яса/агро
                           last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 6. Журнал інцидентів у реальному часі (Цифровий двійник)
CREATE TABLE real_time_events (
                                  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
                                  event_type VARCHAR(100) NOT NULL, -- AIR_RAID, EQUIPMENT_FAILURE, WEATHER_WARNING, FIRE
                                  severity VARCHAR(50) NOT NULL, -- LOW, MEDIUM, HIGH, CRITICAL
                                  description TEXT,
                                  affected_line_id UUID REFERENCES production_lines(id), -- Може бути NULL, якщо подія глобальна (наприклад, тривога)
                                  event_start TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                  event_end TIMESTAMP, -- Заповнюється, коли інцидент вичерпано
                                  is_resolved BOOLEAN DEFAULT FALSE
);

-- 7. Зв'язок подій та реакції системи (Лог рішень алгоритму)
CREATE TABLE algorithm_interventions (
                                         id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
                                         event_id UUID REFERENCES real_time_events(id),
                                         plan_id UUID REFERENCES production_plans(id),
                                         action_taken TEXT NOT NULL, -- Наприклад: "Знижено потужність на 50%", "Перенаправлено логістику"
                                         estimated_loss_saved NUMERIC(15, 2), -- Оцінка збережених коштів/сировини
                                         created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);