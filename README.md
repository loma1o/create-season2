# Create Friends · тест обновлений второго сезона

## Установка в Prism Launcher

1. В Prism нажмите **Добавить экземпляр → Импорт**.
2. Вставьте адрес ZIP в поле ссылки и нажмите **ОК**.

   ```text
   https://loma1o.github.io/create-season2/Create-Friends-S2-Test-Prism.zip
   ```

3. Запустите **Create Friends - Season 2 Test**. Если Prism попросит выбрать Java, укажите Java 21. Перед каждым запуском игры packwiz проверит обновления.

## Проверка

В версии `0.1.1` одна палка и один булыжник дают три палки. Чтобы проверить обновление с `0.1.0`, полностью закройте Minecraft, запустите тот же профиль через Prism и повторите рецепт в прежнем одиночном мире. В первом выпуске он давал две палки. Тест использует Minecraft 1.21.1, NeoForge 21.1.256, Paxi и YUNG’s API.

## Выпуск обновления тестового канала

Измените файлы в `test`, укажите новую версию в `test/pack.toml` и из папки `test` выполните `packwiz refresh`. Опубликуйте файлы вместе с изменениями `index.toml` и `pack.toml` в `main`. После развёртывания GitHub Pages игроки получат обновление при следующем запуске. [Документация packwiz](https://packwiz.infra.link/tutorials/installing/packwiz-installer/)
