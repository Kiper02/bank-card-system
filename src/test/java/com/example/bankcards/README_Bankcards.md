# Тесты

## Структура тестов

- `controller/` - тесты REST контроллеров (используют MockMvc)
- `service/` - unit тесты сервисов (используют Mockito)

## Запуск тестов

```bash
# Все тесты
./mvnw test

# Только контроллеры
./mvnw test -Dtest=*ControllerTest

# Только сервисы
./mvnw test -Dtest=*ServiceTest

# С отчетом о покрытии
./mvnw test jacoco:report