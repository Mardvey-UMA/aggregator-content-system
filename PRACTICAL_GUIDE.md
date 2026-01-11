# Практический гайд: Как искать и парсить статьи

## Habr.com

### 1. Получить статьи пользователя

```bash
URL: https://habr.com/kek/v2/articles?user={login}&page=1&perPage=20
```

**Примеры:**
```bash
# Статьи пользователя flancer
https://habr.com/kek/v2/articles?user=flancer&fl=ru&hl=ru&page=1&perPage=20

# Статьи пользователя с пагинацией (страница 2)
https://habr.com/kek/v2/articles?user=flancer&fl=ru&hl=ru&page=2&perPage=20
```

**Парсинг:**
```python
import requests

def get_user_articles(username, page=1):
    resp = requests.get("https://habr.com/kek/v2/articles", params={
        'user': username,
        'fl': 'ru',
        'hl': 'ru',
        'page': page,
        'perPage': 20
    })
    data = resp.json()

    # ID статей
    article_ids = data['publicationIds']

    # Метаданные (без текста!)
    for aid in article_ids:
        article = data['publicationRefs'][aid]
        print(f"ID: {aid}")
        print(f"Заголовок: {article['titleHtml']}")
        print(f"Дата: {article['timePublished']}")
        print(f"Теги: {[t['titleHtml'] for t in article.get('tags', [])]}")
        print(f"Хабы: {[h['title'] for h in article.get('hubs', [])]}")
        print(f"Просмотры: {article['statistics']['readingCount']}")
        print()

    return article_ids

# Получить полный текст статьи
def get_full_article(article_id):
    resp = requests.get(f"https://habr.com/kek/v2/articles/{article_id}", params={
        'fl': 'ru', 'hl': 'ru'
    })
    return resp.json()  # Здесь есть textHtml!
```

---

### 2. Получить статьи компании

```bash
URL: https://habr.com/kek/v2/articles?company={alias}&page=1&perPage=20
```

**Примеры:**
```bash
# Статьи RUVDS
https://habr.com/kek/v2/articles?company=ruvds&fl=ru&hl=ru&page=1&perPage=20

# Статьи Яндекс
https://habr.com/kek/v2/articles?company=yandex&fl=ru&hl=ru&page=1&perPage=20
```

---

### 3. Получить статьи по хабу ⭐

```bash
URL: https://habr.com/kek/v2/articles?hub={alias}&sort=all&page=1&perPage=20
```

**Важно:** `sort=all` - **ОБЯЗАТЕЛЬНО!**

**Примеры:**
```bash
# Статьи из хаба Python
https://habr.com/kek/v2/articles?hub=python&sort=all&fl=ru&hl=ru&page=1&perPage=20

# Хаб JavaScript
https://habr.com/kek/v2/articles?hub=javascript&sort=all&fl=ru&hl=ru&page=1&perPage=20

# Хаб ИИ
https://habr.com/kek/v2/articles?hub=artificial_intelligence&sort=all&fl=ru&hl=ru&page=1&perPage=20
```

**Доступные хабы:**
| Хаб | URL |
|-----|-----|
| Python | `python` |
| JavaScript | `javascript` |
| Java | `java` |
| C++ | `cpp` |
| Go | `go` |
| ИИ | `artificial_intelligence` |
| Машинное обучение | `machine_learning` |
| Data Science | `data_science` |

---

### 4. Получить новости по хабу

```bash
URL: https://habr.com/kek/v2/news/context?context_hub_alias={alias}&selection=date&per_page=20
```

**Примеры:**
```bash
# Новости Python
https://habr.com/kek/v2/news/context?context_hub_alias=python&selection=date&fl=ru&hl=ru&per_page=20
```

---

## VC.ru

### 1. Получить ID пользователя

```bash
URL: https://api.vc.ru/v2.7/subsite?uri={username}
```

**Примеры:**
```bash
# Получить ID пользователя
https://api.vc.ru/v2.7/subsite?uri=artem&markdown=false

# Получить ID компании
https://api.vc.ru/v2.7/subsite?uri=yandex&markdown=false
```

**Ответ:**
```json
{
  "result": {
    "id": 1276758,
    "name": "Artem A",
    "nickname": "artem",
    "type": 1,
    "counters": {
      "subscribers": 35
    }
  }
}
```

**Извлечь ID из `result.id`** - он нужен для timeline!

---

### 2. Получить статьи пользователя/компании

```bash
URL: https://api.vc.ru/v2.8/timeline?subsitesIds={id}&sorting={sort}&markdown=false
```

**Сортировка:**
| Параметр | Описание |
|----------|----------|
| `new` | Новые |
| `hotness` | Популярные |
| `day` | Лучшее за день |
| `week` | Лучшее за неделю |
| `month` | Лучшее за месяц |

**Примеры:**
```bash
# Новые статьи пользователя (ID: 1276758)
https://api.vc.ru/v2.8/timeline?subsitesIds=1276758&sorting=new&markdown=false

# Популярные статьи
https://api.vc.ru/v2.8/timeline?subsitesIds=1276758&sorting=hotness&markdown=false

# Лучшее за день
https://api.vc.ru/v2.8/timeline?subsitesIds=1276758&sorting=day&markdown=false
```

**Ответ:**
```json
{
  "result": {
    "items": [
      {
        "type": "entry",
        "data": {
          "id": 2272647,
          "title": "Заголовок статьи",
          "date": 1760378515,
          "url": "https://vc.ru/life/2272647-...",
          "counters": {
            "views": 1063,
            "comments": 1,
            "favorites": 0
          },
          "blocks": [
            // ТУТ ВСЁ СОДЕРЖИМОЕ СТАТЬИ!
          ]
        }
      }
    ],
    "hasMore": true
  }
}
```

---

## Парсинг контента

### Habr - извлечение текста

```python
def parse_habr_article(article_id):
    # Получить статью
    resp = requests.get(f"https://habr.com/kek/v2/articles/{article_id}", params={
        'fl': 'ru', 'hl': 'ru'
    })
    data = resp.json()

    # Метаданные
    result = {
        'id': data['id'],
        'title': data['titleHtml'],
        'author': data['author']['alias'],
        'date': data['timePublished'],
        'tags': [t['titleHtml'] for t in data.get('tags', [])],
        'hubs': [h['title'] for h in data.get('hubs', [])],
        'views': data['statistics']['readingCount'],
        'text_html': data['textHtml'],  # Полный HTML!
    }

    return result
```

---

### VC.ru - извлечение текста

```python
def parse_vc_article(article_data):
    # article_data - это элемент из timeline
    result = {
        'id': article_data['id'],
        'title': article_data['title'],
        'author': article_data['author']['name'],
        'date': article_data['date'],
        'url': article_data['url'],
        'views': article_data['counters']['views'],
        'blocks': article_data['blocks'],  # Содержимое!
    }

    # Извлечь текст из blocks
    text_parts = []
    for block in article_data['blocks']:
        if block['type'] == 'text':
            text_parts.append(block['data']['text'])
        elif block['type'] == 'header':
            level = block['data'].get('level', 2)
            text_parts.append('#' * level + ' ' + block['data']['text'])
        elif block['type'] == 'quote':
            text_parts.append('> ' + block['data']['text'])

    result['text'] = '\n\n'.join(text_parts)
    return result
```

---

## Теги и темы

### Habr

**Теги:**
```python
tags = article['tags']  # [{"titleHtml": "python"}, ...]

# Список тегов
[tag['titleHtml'] for tag in article['tags']]
# → ['python', 'тестирование', 'flask']
```

**Хабы (темы):**
```python
hubs = article['hubs']  # [{"title": "Python"}, ...]

[h['title'] for h in article['hubs']]
# → ['Python', 'Тестирование веб-сервисов']
```

**Фильтрация:**
```python
# Статьи по хабу Python
requests.get("https://habr.com/kek/v2/articles", params={
    'hub': 'python',
    'sort': 'all',
    'fl': 'ru',
    'hl': 'ru'
})
```

---

### VC.ru

**Теги:**
```python
tags = article_data.get('tags', [])

# Список тегов
[tag['title'] for tag in tags]
```

**Блог:**
```python
subsite = article_data.get('subsite', {})
subsite['name']  # Имя блога
subsite['urlName']  # URL блога
```

**Категория:**
```python
subsite_info.get('category')  # Категория (если есть)
```

---

## Получение изображений

### Habr

```python
import re
from pathlib import Path

def extract_images_habr(article_data):
    """Извлечь URL изображений из статьи Habr"""
    text_html = article_data.get('textHtml', '')
    lead_image = article_data.get('leadData', {}).get('imageUrl')

    images = []

    # Обложка
    if lead_image:
        images.append(lead_image)

    # Из img тегов в HTML
    img_pattern = r'<img[^>]+src="([^"]+)"'
    images.extend(re.findall(img_pattern, text_html))

    return list(set(images))  # Убрать дубликаты


def download_habr_image(url, output_dir):
    """Скачать изображение"""
    resp = requests.get(url, timeout=10)

    # Имя файла из URL
    filename = url.split('/')[-1].split('?')[0]
    filepath = Path(output_dir) / filename

    with open(filepath, 'wb') as f:
        f.write(resp.content)

    return str(filepath)
```

---

### VC.ru

```python
def extract_images_vc(article_data):
    """Извлечь UUID изображений из статьи VC.ru"""
    blocks = article_data.get('blocks', [])
    images = []

    for block in blocks:
        if block['type'] in ['media', 'image']:
            items = block['data'].get('items', [])
            for item in items:
                uuid = item['image']['data']['uuid']
                # URL на CDN
                url = f"https://leonardo.osnova.io/{uuid}/"
                images.append({
                    'uuid': uuid,
                    'url': url,
                    'width': item['image']['data']['width'],
                    'height': item['image']['data']['height']
                })

    return images


def download_vc_image(uuid, output_dir):
    """Скачать изображение VC.ru"""
    from pathlib import Path

    output_dir = Path(output_dir)

    # Пробуем WebP, потом JPG
    for fmt in ['webp', 'jpg']:
        url = f"https://leonardo.osnova.io/{uuid}/-/format/{fmt}/"
        try:
            resp = requests.get(url, timeout=10)
            if resp.status_code == 200:
                filename = f"{uuid}.{fmt}"
                filepath = output_dir / filename

                with open(filepath, 'wb') as f:
                    f.write(resp.content)

                return str(filepath)
        except:
            continue

    return None
```

---

## Полный пример: Парсер статей

```python
import requests
from pathlib import Path
import json
from datetime import datetime

class ArticleParser:
    """Универсальный парсер статей"""

    def parse_habr_user(self, username, limit=10):
        """Парсинг статей пользователя Habr"""
        articles = []

        page = 1
        while len(articles) < limit:
            # Получить список
            resp = requests.get("https://habr.com/kek/v2/articles", params={
                'user': username,
                'fl': 'ru',
                'hl': 'ru',
                'page': page,
                'perPage': 20
            })
            data = resp.json()

            article_ids = data.get('publicationIds', [])
            if not article_ids:
                break

            # Получить полный контент каждой статьи
            for aid in article_ids:
                if len(articles) >= limit:
                    break

                resp2 = requests.get(f"https://habr.com/kek/v2/articles/{aid}", params={
                    'fl': 'ru', 'hl': 'ru'
                })
                article = resp2.json()

                articles.append({
                    'id': article['id'],
                    'title': article['titleHtml'],
                    'text': article['textHtml'],
                    'author': article['author']['alias'],
                    'date': article['timePublished'],
                    'tags': [t['titleHtml'] for t in article.get('tags', [])],
                    'hubs': [h['title'] for h in article.get('hubs', [])],
                })

            page += 1

        return articles

    def parse_vc_user(self, username, limit=10):
        """Парсинг статей пользователя VC.ru"""
        # 1. Получить ID
        resp = requests.get("https://api.vc.ru/v2.7/subsite", params={
            'uri': username,
            'markdown': 'false'
        })
        subsite_id = resp.json()['result']['id']

        # 2. Получить статьи
        resp = requests.get("https://api.vc.ru/v2.8/timeline", params={
            'subsitesIds': subsite_id,
            'sorting': 'new',
            'markdown': 'false'
        })
        data = resp.json()

        articles = []
        for item in data['result']['items']:
            if len(articles) >= limit:
                break

            if item['type'] == 'entry':
                article = item['data']

                # Извлечь текст из blocks
                text_parts = []
                for block in article.get('blocks', []):
                    if block['type'] == 'text':
                        text_parts.append(block['data']['text'])

                articles.append({
                    'id': article['id'],
                    'title': article['title'],
                    'text': '\n\n'.join(text_parts),
                    'author': article['author']['name'],
                    'date': datetime.fromtimestamp(article['date']).isoformat(),
                    'url': article['url']
                })

        return articles

    def save_to_json(self, articles, filename):
        """Сохранить в JSON"""
        with open(filename, 'w', encoding='utf-8') as f:
            json.dump(articles, f, ensure_ascii=False, indent=2)


# Использование
parser = ArticleParser()

# Habr
articles_habr = parser.parse_habr_user('flancer', limit=5)
parser.save_to_json(articles_habr, 'habr_articles.json')

# VC.ru
articles_vc = parser.parse_vc_user('artem', limit=5)
parser.save_to_json(articles_vc, 'vc_articles.json')
```

---

## Быстрая шпаргалка

### Habr

| Что нужно | URL |
|-----------|-----|
| Статьи юзера | `/kek/v2/articles?user={login}` |
| Статьи компании | `/kek/v2/articles?company={alias}` |
| Статьи по хабу | `/kek/v2/articles?hub={alias}&sort=all` |
| Полная статья | `/kek/v2/articles/{id}` |
| Комментарии | `/kek/v2/articles/{id}/comments` |

**Темы:** `hubs[]` → `title`
**Теги:** `tags[]` → `titleHtml`
**Текст:** `textHtml`

---

### VC.ru

| Что нужно | URL |
|-----------|-----|
| ID юзера | `/v2.7/subsite?uri={name}` |
| Статьи юзера | `/v2.8/timeline?subsitesIds={id}` |
| Сортировка | `sorting={new|hotness|day}` |

**Текст:** В `blocks[]` внутри timeline!
**Картинки:** UUID → `leonardo.osnova.io/{uuid}/`
