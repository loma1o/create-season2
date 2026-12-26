"""The two indexes live inside the starter book and use the standard chapter browser."""
from pages import base, aliases, chapter, entry, p, craft
import json
import re

# Short contents labels. The open page always shows the complete item or enchantment name.
titles = {
    'Джунглевая пиранья':'Пиранья джунглей', 'Серебристая сельдь':'Серебр. сельдь',
    'Бездонный удильщик':'Бездон. удильщик', 'Коралловая императрица':'Корал. императрица',
    'Императорская арована':'Импер. арована', 'Малоротая макропинна':'Малор. макропинна',
    'Суматранский барбус':'Барбус Суматры', 'Африканская рыба-бабочка':'Афр. рыба-бабочка',
    'Иссушенная костянка':'Иссуш. костянка', 'Атлантическая треска':'Атлант. треска',
    'Тихоокеанский палтус':'Тихоок. палтус', 'Атлантический палтус':'Атлант. палтус',
    'Атлантическая сельдь':'Атлант. сельдь', 'Синежаберный солнечник':'Синеж. солнечник',
    'Коричневая грибная рыба':'Бурая гриб. рыба', 'Красная грибная рыба':'Красная гриб. рыба',
    'Обсидиановая рыба':'Обсид. рыба',
    'Взрывоустойчивость':'Взрывозащита', 'Защита от снарядов':'От снарядов',
    'Подводное дыхание':'Дыхание в воде', 'Пронзающая стрела':'Пронз. стрела',
    'Быстрая перезарядка':'Перезарядка', 'Проклятие несъёмности':'Несъёмность',
    'Бесконечный колчан':'Бескон. колчан', 'Отражающая защита':'Отраж. защита',
    'Устойчивое положение':'Устойчивость', 'Хроматическая аберрация':'Хром. аберрация',
    'Благословение природы':'Дар природы', 'Проклятие проводимости':'Проводимость',
    'Дополнительное здоровье':'Доп. здоровье', 'Отсасывание здоровья':'Отток здоровья',
    'Устойчивость к ядам':'Защита от яда', 'Полное воспоминание':'Воспоминание',
    'Связанный инвентарь':'Связь инвентаря', 'Телепортация на привязи':'Прыжок на привязи',
    'Проклятие увядания':'Увядание', 'Проклятие незрелости':'Незрелость',
    'Проклятие вечной жизни':'Вечная жизнь', 'Гравитационная настройка':'Настр. гравитации',
    'Небесная установка':'Небесн. установка', 'Восстановление картофеля':'Возврат картофеля',
    'Пожиратель соседей':'Пожир. соседей', 'Гравитационная пушка':'Гравит. пушка',
    'Восстановление маны':'Возврат маны',
}

def ref(key, title):
    return '['+key+'|'+title+']'


fish = json.loads((base/'content'/'fish.json').read_bytes())
chapter('fish', 'Альманах рыболова', 'salmon',
        'Условия ловли, редкость и вес для 126 видов. Пометка «Чаще» обозначает бонус к шансу. Каждый бонус действует и по отдельности.\n\n[>03.1|Снасти] · [>03.2|Вываживание]',
        parent='03', order=1)
places = ['Любая вода','Реки и озёра','Разные биомы','Побережья','Океаны','Тёплый океан',
          'Глубокий океан','Под землёй','Лава Незера','Воды Края']
for i, habitat in enumerate(fish['habitats']):
    code = 'waters'+str(i)
    group = [r for r in fish['fish'] if r['habitat']==i]
    group.sort(key=lambda r:r['name'].lower().replace('ё','е'))
    for r in group:
        ident = 'catch_'+r['code']
        # Reuse the exact vanilla item + model already supplied by the season resource pack.
        item = r['item']
        if r['model']:
            name = json.dumps(dict(text=r['name'],italic=False), ensure_ascii=False, separators=(',',':'))
            item += "[minecraft:custom_model_data=%d,minecraft:custom_name='%s']" % (r['model'],name)
        aliases[ident] = item
    note = ('Нужна вода без доступа к небу. В пределах 64 блоков над поплавком должно быть хотя бы шесть блоков природного камня.'
            if i==7 else 'Нажатие на название улова откроет его условия и диапазон веса.')
    chapter(code, places[i], 'catch_'+group[0]['code'], habitat+'.\n\n'+note, parent='fish', order=i+1)
    for n,r in enumerate(group):
        ident = 'catch_'+r['code']
        mod = r['mod']
        label = titles.get(r['name'], r['name'])
        if mod:
            label += ' · '+{'Aquaculture':'AQ','Hybrid Aquatic':'HA','Upgrade Aquatic':'UA'}[mod]
        entry('fish/'+r['code'],label,ident,code,n+1)
        title = ref(ident,r['name']) + ('\n'+mod if mod else '')
        text = title+'\n\n**'+r['weight']+'**\n'+r['conditions']
        if r['bonus']:
            text += '\n\n'+r['bonus']
        p(r['rarity'], text, map_items=False)
        if r['model']:
            craft('reelrivals:lure_'+r['code'], title='Приманка',
                  text='Во второй руке эта [friends_nature_compat:fishing_lure|приманка] повышает шанс поймать именно этот вид.\n\n'+ref('>'+code,'К списку видов'))
            continue
        if i==7:
            info = 'Над поплавком нужно хотя бы шесть блоков природного камня в пределах 64 блоков. Вода должна быть закрыта от неба.'
        elif i==8:
            info = 'Для ловли в лаве подходит [netherdepthsupgrade:lava_fishing_rod|лавовая удочка].'
        else:
            info = ''
        if len(group) > 1:
            others = [group[(n+offset)%len(group)] for offset in range(1, min(len(group), 2 if info else 4))]
            info += ('\n\n' if info else '')+'В этом разделе\n'+'\n'.join(ref('>fish/'+other['code'],other['name']) for other in others)
        else:
            info = 'Это единственный вид в альманахе для вод Края.\n\n[>09.1|Портал в Край]'
        p(places[i],info+'\n\n'+ref('>'+code,'К списку видов')+' · [>03.2|Улов]', map_items=False)


# Active targets use their real item in addition to the name. Broad classes remain prose.
tools = {
    'Ботинки':'iron_boots','Шлем':'iron_helmet','Поножи':'iron_leggings','Нагрудник':'iron_chestplate',
    'Булава':'mace','Трезубец':'trident','Лук':'bow','Арбалет':'crossbow','Удочка':'fishing_rod',
    'Элитры':'elytra','Щит':'shield','Кирка':'iron_pickaxe','Топор':'iron_axe','Ножницы':'shears',
    'Мотыга':'iron_hoe','Бирка для ошейника':'redomesticate:collar_tag','Капюшон':'caverns_and_chasms:cowl',
    'Страддлборд':'alexsmobs:straddleboard','Баклер':'piglinproliferation:buckler',
    'Строительный пояс':'caverns_and_chasms:toolbelt','Кисть':'brush','Картофельная пушка':'create:potato_cannon',
    'Реактивный ранец':'create_sa:andesite_jetpack_chestplate','Портативная дрель':'create_sa:portable_drill',
    'Магнитная блокопушка':'create_sa:block_picker','Огнемёт':'create_sa:flamethrower',
    'Абордажный венчик':'create_sa:grapplin_whisk','Соляная табличка':'galosphere:saltbound_tablet',
    'Рогатка':'supplementaries:slingshot',
}
pairs = {
    'Колчан и обеденная корзинка':'[supplementaries:quiver|Колчан] и [supplementaries:lunch_basket|обеденная корзинка]',
    'Трезубец и меч Медузы':'[trident|Трезубец] и [northstar_structures:medusa_sword|меч Медузы]',
    'Нагрудник и поножи':'[iron_chestplate|Нагрудник] и [iron_leggings|поножи]',
    'Мечи и булавы':'[iron_sword|Мечи] и [mace|булавы]',
    'Мечи и топоры':'[iron_sword|Мечи] и [iron_axe|топоры]',
    'Баллоны со сжатым воздухом':'Баллоны с воздухом\n[create:copper_backtank|Медный] · [create:netherite_backtank|Незеритовый]',
}
examples = {
    'Молоты Края':'betterend:iron_hammer', 'Броня':'iron_chestplate',
    'Мечи':'iron_sword', 'Ножи':'farmersdelight:iron_knife',
}
terms = {
    'костная мука':'bone_meal','мотыга':'iron_hoe', 'магме':'magma_block', 'меча':'iron_sword',
    'трезубцем':'trident', 'трезубец':'trident', 'громоотводом':'lightning_rod', 'элитры':'elytra',
    'колчан':'supplementaries:quiver', 'Колчан':'supplementaries:quiver', 'корзинка':'supplementaries:lunch_basket',
    'алмазной руды':'diamond_ore', 'алмазов':'diamond', 'щитом':'shield', 'Лук':'bow',
    'доска':'alexsmobs:straddleboard', 'Доска':'alexsmobs:straddleboard', 'доске':'alexsmobs:straddleboard',
    'спектральными стрелами':'spectral_arrow','стрелами с эффектами':'tipped_arrow',
    'Стрела':'arrow', 'стрелы':'arrow', 'стрела':'arrow', 'стрелу':'arrow',
}
bonus_items = re.compile(r'\b(?:'+'|'.join(map(re.escape,terms))+r')\b')
enchants = json.loads((base/'content'/'enchantments.json').read_bytes())
for n,(title, icon, intro) in enumerate((
        ('Снаряжение','iron_chestplate','Броня, передвижение и оружие ближнего и дальнего боя.'),
        ('Инструменты','iron_pickaxe','Добыча, ферма, рыбалка, механизмы Create и магия.'),
        ('Питомцы и прочее','redomesticate:collar_tag','Эффекты ошейников, проклятия и служебные чары.'))):
    chapter('spells'+str(n), title, icon, intro+'\n\n[>12.2|Все разделы]', parent='12', order=n+1)
sections = ['Ремонт', 'Броня', 'Передвижение', 'Ближний бой', 'Особое оружие', 'Луки и арбалеты',
            'Щиты и баклеры', 'Инструменты', 'Ферма', 'Рыбалка','Create', 'Магия', 'Защита питомца',
            'Питомец в бою','Помощь питомца', 'Проклятия','Служебные чары']
for i, g in enumerate(enchants['groups']):
    tag = 'e%02d' % i
    parent = 'spells' + ('0' if i < 7 else '1' if i < 12 else '2')
    chapter(tag,sections[i], g['icon'], (g['intro'] or g['name']+'.')+'\n\n[>12.2|Все разделы]',
            parent=parent, order=i+1)
    group = [r for r in enchants['enchantments'] if r['group']==i]
    group.sort(key=lambda r:r['name'].lower().replace('ё','е'))
    for n,r in enumerate(group):
        item = tools.get(r['target'])
        example = examples.get(r['target'])
        title = titles.get(r['name'],r['name'])
        mod = ''
        if title=='Раскол души':
            mod = 'Occultism' if r['id'].startswith('occultism:') else 'Luminous Nether'
            title += ' · '+mod[0]
        entry('charms/'+r['id'].replace(':','/'), title, item or example or g['icon'], tag, n+1)
        target = ref(item,r['target']) if item else pairs.get(r['target'], r['target'])
        intro = '**'+r['name']+'**'+ ('\n'+mod if mod else '') + '\n\n'+target
        if i!=16:
            intro += '\n\nВ добыче до **%s**\nС усилением до **%s**' % (r['loot'],r['maximum'])
        intro += '\n\n'+ref('>'+tag,'К списку чар')
        p(sections[i],intro,extra=[example] if example else (),map_items=False)
        text = r['bonus'].replace('~ПКМ~','**ПКМ**')
        text = re.sub(bonus_items, lambda m: ref(terms[m[0]], m[0]), text)
        p('Как работает',text,map_items=False)
