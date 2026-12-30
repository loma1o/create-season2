# Аудит управления: родные клавиши и реальные конфликты

Проверка 30.12.2026: 456 зарегистрированных KeyMapping в загруженной сборке. У 303 есть штатная клавиша, у 153 назначение штатно пустое. Старый профиль менял 100 действий, из них 22 были ошибочно оставлены без клавиши, хотя у них есть native default. Сравнение выполнено по живому списку и колонке `upstream` прежнего профиля для 100 изменённых назначений; после V4 `controls-v4.defaults.tsv` показывает уже непосредственно объявленные native значения.

52 группы точных совпадений (245 назначений) — **не 52 подтверждённых конфликта**. Условия обработчиков проверены по установленным версиям модов. NeoForge распределяет совпавшие KeyMapping, а отдельные callback могут читать физическую клавишу и вообще не учитывать модификатор. Конфликты, зависящие от экипировки, могут возникать, когда один предмет в основной руке, другой во второй, или игрок управляет механизмом дистанционно.

## Приоритетные переназначения (предложение, не применено)

Сохраняем базовые WASD, прыжок, бег, приседание, цифры хотбара, атаку/использование, карту M, список игроков Tab. Не удаляем значимые действия; редко используемые интерфейсы переносим на отдельные сочетания. Ниже приведены варианты, свободные по текущему native списку либо разделённые по GUI; для сырых GLFW обработчиков требуется проверка в игре. Не все перечисленные назначения обязаны конфликтовать в каждом состоянии.

| Клавиша | Подтверждённая причина | Предлагаемое разделение |
|---|---|---|
| K | Iris переключает шейдеры, Quark фиксирует поворот блока, Physics Goggles открывают редактор наложений при ношении. | Quark **K**, Iris **Ctrl+K**, редактор очков **Ctrl+8**. |
| B | Diet, Sophisticated, Backpacked, Occultism, waypoint и CBBEES planner; даже экипированный рюкзак/сумка не исключает другие. | Sophisticated **B**, Backpacked **Alt+B**, Occultism **Ctrl+B**, Diet **F7**, waypoint **Ctrl+N**, CBBEES browser **Shift+B**. |
| G | Curios и Mobile stock ticker независимо от предмета; Xaero party; также магия, очки и транспорт. | Dragon/walker G по режиму; Curios **F6**, stock ticker **Ctrl+F7**, party **Ctrl+G**, Ars head curio **Shift+G**, Thaumaturge misc **Alt+I**, force gizmo **Ctrl+5**, Springs dash **Alt+7**. |
| H | Mobile Networks открывает экран, ragdoll срабатывает на каждый клик, Kart меняет флаг HUD даже пешком; лампа, приборы и экипировка не гарантируют исключения. | Headlamp **H**, ragdoll **Backslash**, Kart **Ctrl+H**, Networks **Ctrl+F6**, capture GIF **Ctrl+F10**, hover **Alt+K**, monitor HUD **Ctrl+L**, diagram **Ctrl+6**, horn **Ctrl+U**. |
| R | Iris reload без условия предмета, Iron wheel, Elixirum menu и Quark variant; CBBEES planner одновременно с книгой. | Iron **R**, Iris reload **Ctrl+F4**, Elixirum **Alt+R**, Quark variant **Ctrl+,**, Railways overlay **Ctrl+R**, dragon dismount **Alt+G**, CBBEES start **Shift+R**, launcher detach **Right Ctrl**. Отдельно проверить camera/controller/dashpanel в активном режиме. |
| V | Iron cast, Ars HUD, рюкзаки, Cataclysm и ряд инструментов. | Iron **V**; Ars HUD **Shift+V**, Backpacked management **Ctrl+P**, Occultism ender bag **Alt+V**, quiver **Ctrl+V** (проверить на экране), Cataclysm ability/boots **Alt+4/Alt+3**, radar **PageDown**, wiring **Alt+L**, drone view **Alt+P**, launcher power **Alt+F**, Springs release **Alt+8**; walker crab только в режиме пилота. |
| Z/X/C/Y | Z переключает target lock камеры дракона даже пешком; C рюкзак Sophisticated действует на наведённый блок, не только GUI; Ars проверяет предмет, но не исключает позу. | Personality **Z/C**; dragon target lock **Shift+Z**, CBBEES Undo/Redo **Ctrl+Z/Ctrl+Y**, Ars slots **[ / ]**, book **Y**, backpack interaction **Ctrl+C** (проверить GUI), ArPhEx ability **Alt+C**, Cataclysm helmet/chestplate **Alt+1/Alt+2**, minimap settings **Alt+M**, Aero remote use **Ctrl+F12**, Springs open/boost **Alt+5/Alt+6**. Remote walker Z + sit требует отдельной проверки/контекста. |
| J | ToastControl очищает уведомления глобально; Pouch и board могут открыться одновременно с HUD. | MCA HUD **J**, clear toasts **Shift+J**, Ars Elemental pouch **Alt+J**, courier board **Ctrl+M**, goggles mode **Ctrl+7**. |
| U/N/O | Corpse, MCA skin, waypoint panel, Thaumaturgy, Occultism и Iris имеют независимые обработчики. | Waypoints **U**, corpse **Alt+U**, skin library **Shift+U**, aura mode **Alt+-**, Thaumonomicon **N**, Occultism remote **Alt+N**, Iris menu **O**, flux signs **Alt+O**. Aura mark I можно оставить (FTB editor I только GUI). |
| F8/F9 | F8 Friends Preferences в мире, Gadgets replay только ScreenEvent; Advanced Weather обе кнопки при debug overlay, F9 FramedBlocks обновляет culling наведённого блока. | F8 **Friends + Gadgets** (контекстное разделение), AW history/transitions **Ctrl+F8/Ctrl+F9**, FramedBlocks **F9**. |
| 1/2/3 | Explosion Overhaul HUD только при сканировании (OP/singleplayer), но `InputEvent.Key` сравнивает `getKey()` и игнорирует модификаторы. | Отдельные физические **Home/End/Insert** для accept/decline/info. Не Ctrl+1/2/3: они по-прежнему сработают по голой цифре. |
| Tab | Springs посылает активацию карты при consumeClick без проверки режима транспорта. | Tab оставить для списка/посохов/режима пилота; Springs punchcard **Alt+9**. |
| Alt + колесо | Iron spell bar меняет выбранное заклинание и отменяет ScrollEvent при наличии spell count, даже когда Create tool ожидает прокрутку; существующий ToolScrollMixin исключает только два Bits N Tracks инструмента. | Create **левый Alt**, Iron spell bar modifier **мышь 5** (если есть), либо **правый Alt** (проверить раскладку). |

Редкие меню и утилиты оставлены доступными; добровольно можно убрать только необязательные инструменты отладки вроде capture GIF / ручного reload/cull, но не боевые, транспортные, магические и инвентарные действия. Заранее не выключаем их.

## Что сохраняем из контекстных совпадений

- Tab `key.createthrusters.physics_staff.rotate` и `simulated.keyinfo.rotate_mode`: `PhysicsStaffActionInputMixin.rotateBoundStaff` для powered staff возвращает собственную проверку активного drag, а для обычного остаётся штатное управление. Vanilla player-list может показываться в multiplayer одновременно с вращением (визуальная таблица, не вторая игровая мутация). MagneticGun имеет отдельную проверку активного drag и existing mixin убирает fallback на player-list. Toolgun menu и rotate разделяются предметом, но две руки требуют проверки. Не переносим все действия с Tab.
- F `key.swapOffhand` и `key.thaumaturge.change_focus`: `CasterKeyHandler` проверяет имеющийся FocusCaster и намеренно очищает очередь vanilla swap, если одинаковая кнопка. Без кастера F меняет руку. Let It Walk использует F только в управлении, `DrivingKeys` исключает одновременные world bindings на общих кнопках. Для прямых raw callbacks и remote pilot отдельно проверять состояние.
- WASD, Shift, Ctrl, Space, мышь: совпадения обычного движения, инструментов, транспортных режимов и экранов не являются основанием для удаления. CBC pitch на C требует cannon vehicle, Personality crawl исключает пассажира. GUI Ponder/JEI/FTB/PowerGrid и привычные Minecraft кнопки сохраняем.
- B/G/H/V/R не становятся безопасными просто потому, что некоторые моды проверяют экипировку. Например, H headlamp и helmet HUD могут сосуществовать. У raw callback также проверяем, учитывает ли он modifier.

## Полный перечень групп

Снимок точных совпадений ниже отражает исходные назначения, а не подтверждённые конфликты. Список автоматически пересчитывается `AuditBindings.ps1` по нативному манифесту.

| Точное назначение | ID действий |
|---|---|
| `key.keyboard.1` | `key.explosionoverhaul.accept_scan`, `key.hotbar.1` |
| `key.keyboard.2` | `key.explosionoverhaul.decline_scan`, `key.hotbar.2` |
| `key.keyboard.3` | `key.explosionoverhaul.info_scan`, `key.hotbar.3` |
| `key.keyboard.a` | `key.create_kart.Kart_Left`, `key.jei.bookmark`, `key.left` |
| `key.keyboard.b` | `gui.xaero_new_waypoint`, `key.appleseed.diet`, `key.backpacked.open_backpack`, `key.cbbees.open_schematic_browser`, `key.occultism.backpack`, `key.sophisticatedbackpacks.open_backpack` |
| `key.keyboard.backspace` | `key.cbbees.stop_action`, `key.jei.recipeBack` |
| `key.keyboard.c` | `key.arphex.power_bind`, `key.ars_nouveau.open_book`, `key.bookofdragons.secondary_ability`, `key.botania_corporea_request`, `key.cataclysm.helmet_ability`, `key.createbigcannons.pitch_mode`, `key.personality.crawl`, `key.saveToolbarActivator`, `key.sophisticatedbackpacks.inventory_interaction` |
| `key.keyboard.d` | `key.create_kart.Kart_Right`, `key.ftbquests.gui_quest_panel.edit_desc`, `key.right`, `powergrid.keyinfo.delete_area` |
| `key.keyboard.delete` | `key.ftbquests.gui_editor.delete`, `key.reliable_remover.emi_delete`, `key.reliable_remover.jei_delete` |
| `key.keyboard.down` | `key.create_sa.decrease_reach`, `key.ftbquests.gui.move_down` |
| `key.keyboard.escape` | `key.createthrusters.controller.exit_input`, `key.createthrusters.diagnostic_tablet.exit_reader`, `key.jei.closeRecipeGui` |
| `key.keyboard.f` | `key.let_it_walk.dash`, `key.swapOffhand`, `key.thaumaturge.change_focus` |
| `key.keyboard.f:CONTROL` | `key.ftbquests.gui.search`, `key.jei.focusSearch` |
| `key.keyboard.f1` | `key.cameramonitoring.toggle_overlay`, `key.ftbquests.gui.extended_info` |
| `key.keyboard.f5` | `key.ftbquests.gui_editor.reload_theme`, `key.togglePerspective` |
| `key.keyboard.f8` | `key.advancedweather.history`, `key.friends_nature.spiders`, `key.gadgetsngizmos.tutorial` |
| `key.keyboard.f9` | `framedblocks.key.update_cull`, `key.advancedweather.transitions` |
| `key.keyboard.g` | `create_mobile_packages.keyinfo.open_portable_stock_ticker`, `gui.xaero_pac_key_open_party_screen`, `key.ars_nouveau.head_curio_hotkey`, `key.bookofdragons.open_inventory`, `key.createsprings.pse_dash`, `key.createthrusters.physics_goggles.toggle_force_gizmo`, `key.curios.open.desc`, `key.let_it_walk.flight`, `key.simplytooltips.cycle_tab`, `key.thaumaturge.misc_toggle` |
| `key.keyboard.h` | `create_mobile_packages.keyinfo.open_player_networks_screen`, `key.aeroengineering.monitor_helmet_hud`, `key.create_horns.vehicle_horn`, `key.create_kart.toggle_overlay`, `key.createthrusters.physics_goggles.toggle_diagram`, `key.lightworks.headlamp`, `key.sable_player_ragdoll.ragdoll`, `key.simplytooltips.capture_gif`, `key.thaumaturge.toggle_hover` |
| `key.keyboard.i` | `key.create_thaumaturgy.aura_view_mark`, `key.ftbquests.gui_quest_panel.add_image` |
| `key.keyboard.j` | `key.aerocouriers.open_board`, `key.ars_elemental.open_pouch`, `key.createthrusters.physics_goggles.diagram_interactive_mode`, `key.mcaquests.toggle_hud`, `key.toastcontrol.clear` |
| `key.keyboard.k` | `iris.keybind.toggleShaders`, `key.createthrusters.physics_goggles.edit_overlays_mode`, `quark.keybind.lock_rotation` |
| `key.keyboard.keypad.add` | `gui.xaero_instant_waypoint`, `key.ftbfiltersystem.get_or_filter_hotbar` |
| `key.keyboard.l` | `key.advancements`, `key.ftbquests.gui_quest_panel.add_line` |
| `key.keyboard.left` | `key.cameramonitoring.previous_camera`, `key.ftbquests.gui.move_left` |
| `key.keyboard.left.alt` | `create_tweaked_controllers.keybind.mouse_focus`, `create.keyinfo.alt_modifier`, `create.keyinfo.toolbelt`, `create.keyinfo.toolmenu`, `createcasing.keyinfo.material_selector`, `dndesires.keyinfo.drill_active`, `dndesires.keyinfo.saw_active`, `key.cbbees.schematic_modifier`, `key.climbable_ropes.lock_rope_camera`, `key.create_thaumaturgy.aura_view_hovered`, `key.createthrusters.controller.hologram_depth`, `key.createthrusters.diagnostic_tablet.cycle_mode`, `key.irons_spellbooks.spell_bar_modifier`, `key.let_it_walk.lean`, `keyinfo.copycats.fill_copycat`, `railways.keyinfo.bogey_menu`, `railways.keyinfo.cycle_menu` |
| `key.keyboard.left.control` | `create.keyinfo.ctrl_modifier`, `key.ars_nouveau.open_documentation`, `key.bookofdragons.dragon_sprint`, `key.cbbees.free_aim`, `key.createthrusters.controller.hologram_snap`, `key.createthrusters.entity_launcher.dismount`, `key.createthrusters.entity_launcher.lengthen`, `key.createthrusters.physics_staff.fast_distance`, `key.gadgetsngizmos.camera.exit`, `key.sprint`, `powergrid.keyinfo.alternate_wire_placement` |
| `key.keyboard.left.shift` | `create.keyinfo.shift_modifier`, `key.aeroworks.joystick.free_camera`, `key.createthrusters.claw.escape`, `key.hypertube.tube_escape`, `key.jade.show_details`, `key.jei.pauseRecipeCycling`, `key.sneak` |
| `key.keyboard.n` | `key.occultism.storage_remote`, `key.thaumaturge.thaumonomicon` |
| `key.keyboard.o` | `iris.keybind.shaderPackSelection`, `key.create_thaumaturgy.flux_signs` |
| `key.keyboard.p` | `key.cbbees.program_action`, `key.ftbquests.gui_quest_panel.add_page_break`, `key.socialInteractions` |
| `key.keyboard.q` | `key.drop`, `key.ftbquests.gui_quest_panel.edit_quest_props` |
| `key.keyboard.r` | `create_tweaked_controllers.keybind.mouse_reset`, `iris.keybind.reload`, `key.bookofdragons.dismount`, `key.cameramonitoring.recentre`, `key.cbbees.start_action`, `key.createrailwaysnavigator.route_overlay_options`, `key.createthrusters.entity_launcher.detach`, `key.dashpanels.hold_move_camera`, `key.elixirum.menu`, `key.irons_spellbooks.spell_wheel`, `key.jei.showRecipe`, `key.let_it_walk.grab`, `powergrid.keyinfo.rotate_component`, `quark.keybind.variant_selector` |
| `key.keyboard.right` | `key.cameramonitoring.next_camera`, `key.ftbquests.gui.move_right` |
| `key.keyboard.right.bracket` | `gui.xaero_open_settings`, `key.sophisticatedcore.transfer_to_inventory` |
| `key.keyboard.s` | `key.back`, `key.create_kart.Kart_Backward`, `key.create_tilting_control.joystick_modifier_1`, `key.ftbquests.gui_quest_panel.edit_subtitle`, `powergrid.keyinfo.pick_component` |
| `key.keyboard.space` | `key.arphex.space_press`, `key.create_kart.Kart_Drift`, `key.create_sa.flying`, `key.createornithopterglider.boost_glider`, `key.createthrusters.entity_launcher.shorten`, `key.ftbquests.gui.recenter`, `key.jump` |
| `key.keyboard.t` | `key.chat`, `key.ftbquests.gui_quest_panel.edit_title`, `powergrid.keyinfo.place_trace` |
| `key.keyboard.tab` | `create_tweaked_controllers.keybind.controller_exit`, `key.create_aeronautics_toolgun.open_menu`, `key.create_aeronautics_toolgun.rotate_magnetic_object`, `key.create_tilting_control.joystick_control`, `key.createsprings.activate_punchcard`, `key.createthrusters.physics_staff.rotate`, `key.ftbquests.gui.next_chapter`, `key.let_it_walk.lean_mode`, `key.playerlist`, `simulated.keyinfo.rotate_mode` |
| `key.keyboard.u` | `gui.xaero_waypoints_key`, `key.corpse.death_history`, `key.create_thaumaturgy.aura_view_mode`, `key.jei.showUses`, `key.mca.skin_library` |
| `key.keyboard.up` | `key.create_sa.increase_reach`, `key.ftbquests.gui.move_up` |
| `key.keyboard.v` | `create_radar.key.binocular.use`, `key.aeronautics_fly_by_instruments.wiring_view`, `key.ars_nouveau.selection_hud`, `key.backpacked.open_management`, `key.cataclysm.ability`, `key.cataclysm.boots_ability`, `key.cbbees.drone_view`, `key.createsprings.pse_release`, `key.createthrusters.entity_launcher.cycle_power_mode`, `key.dashpanels.hold_to_open_wiki`, `key.irons_spellbooks.spellbook_cast`, `key.let_it_walk.crab`, `key.occultism.ender_bag`, `supplementaries.keybind.quiver` |
| `key.keyboard.w` | `key.create_kart.Kart_Forward`, `key.create_tilting_control.joystick_modifier_2`, `key.forward`, `key.ponder.ponder` |
| `key.keyboard.x` | `key.ars_nouveau.next_slot`, `key.bookofdragons.grab`, `key.createsprings.pse_boost`, `key.let_it_walk.raise`, `key.loadToolbarActivator`, `powergrid.keyinfo.switch_layer` |
| `key.keyboard.y` | `gui.xaero_minimap_settings`, `key.aeronautics_curios_compat.remote_use`, `key.cataclysm.chestplate_ability`, `key.cbbees.redo` |
| `key.keyboard.z` | `gui.xaero_enlarge_map`, `key.ars_nouveau.previous_slot`, `key.bookofdragons.target_lock`, `key.cameramonitoring.reset_zoom`, `key.cbbees.undo`, `key.createsprings.pse_open`, `key.let_it_walk.lower`, `key.personality.sit`, `quark.keybind.change_hotbar` |
| `key.mouse.left` | `create_radar.key.binocular.fire`, `key.attack`, `key.bookofdragons.primary_ability`, `key.createbigcannons.fire_controlled_cannon`, `key.createthrusters.physics_staff.lock`, `key.gadgetsngizmos.camera.raycast`, `key.jei.cheatOneItem`, `key.jei.showRecipe2` |
| `key.mouse.left:CONTROL` | `key.jei.maxTransferRecipeBookmark`, `key.jei.toggleCheatModeConfigButton`, `key.jei.toggleHideIngredient` |
| `key.mouse.left:SHIFT` | `key.jei.cheatItemStack`, `key.jei.quickMove`, `key.jei.transferRecipeBookmark` |
| `key.mouse.middle` | `key.jei.cheatItemStack2`, `key.pickItem`, `key.sophisticatedcore.sort` |
| `key.mouse.right` | `key.bookofdragons.free_camera`, `key.createthrusters.entity_launcher.fire`, `key.createthrusters.entity_launcher.reel`, `key.createthrusters.physics_staff.drag`, `key.jei.cheatOneItem2`, `key.jei.clearSearchBar`, `key.jei.showUses2`, `key.use` |
| `key.mouse.right:CONTROL` | `key.jei.toggleHideIngredientsWhenNotSearching`, `key.jei.toggleWildcardHideIngredient` |

## Ограничения проверки

Не запускались новые игровые нажатия и не изменялся мир. Причины выше проверены на обработчиках pinned модов; таблица — план второго этапа, а не утверждение, что вся оптимизированная раскладка уже протестирована. При новой установке V4 сначала восстановит native defaults; предложения не применены автоматически. После перезапуска сверить `controls-v4.defaults.tsv`, а при утверждении раскладки проверить выбранные сочетания в игре, в инвентаре, с двумя предметами, на драконах, с обоими посохами и в дистанционном шагоходе.
