# VC.ru Internal API Analysis

**Version:** Multiple (v1.9, v2.7, v2.8)
**Base URL:** `https://api.vc.ru`
**Analysis Date:** 2026-01-09
**Document Version:** 1.0
**Status:** Complete - All Major Endpoints Documented

---

## Executive Summary

VC.ru provides a comprehensive internal API for accessing articles, user/company information, and media content. Unlike Habr, VC.ru API returns **full article content directly in timeline responses**.

### Key Findings

| Endpoint Pattern | Status | Notes |
|-----------------|--------|-------|
| `/v2.7/subsite` | ✅ Working | Get user/company info by URI |
| `/v2.8/timeline` | ✅ Working | Get articles with **full content** |
| `/v1.9/entry/{id}` | ⚠️ Partial | Returns 404, use timeline instead |
| **Media CDN** | ✅ Working | `leonardo.osnova.io/{uuid}/` |

---

## 1. API Endpoints Reference

### 1.1 Subsite Information (User/Company)

```http
GET https://api.vc.ru/v2.7/subsite
```

**Query Parameters:**

| Parameter | Type | Required | Description | Example |
|-----------|------|----------|-------------|---------|
| `uri` | string | Yes | User/company URI | `artem`, `yandex` |
| `markdown` | boolean | No | Return markdown format | `false` |

**Example Request:**
```bash
curl "https://api.vc.ru/v2.7/subsite?uri=artem&markdown=false"
```

**Response:** Subsite object (see Section 2.1)

**Status Codes:**
- `200` - Success
- `404` - Subsite not found

---

### 1.2 Timeline (Articles List)

```http
GET https://api.vc.ru/v2.8/timeline
```

**Query Parameters:**

| Parameter | Type | Required | Description | Example |
|-----------|------|----------|-------------|---------|
| `subsitesIds` | integer | Yes | Subsite ID from `/v2.7/subsite` | `1276758` |
| `sorting` | string | No | Sort order | `new`, `hotness`, `day`, `week`, `month` |
| `markdown` | boolean | No | Return markdown format | `false` |
| `lastId` | integer | No | Last article ID for pagination | `2272647` |

**Sorting Options:**
| Value | Description |
|-------|-------------|
| `new` | Newest first |
| `hotness` | By popularity |
| `day` | Best of day |
| `week` | Best of week |
| `month` | Best of month |

**Example Requests:**
```bash
# Get newest articles
curl "https://api.vc.ru/v2.8/timeline?subsitesIds=1276758&sorting=new&markdown=false"

# Get hotness articles
curl "https://api.vc.ru/v2.8/timeline?subsitesIds=1276758&sorting=hotness&markdown=false"

# Paginate with lastId
curl "https://api.vc.ru/v2.8/timeline?subsitesIds=1276758&lastId=2272647&markdown=false"
```

**Response:** Timeline object with **full article content** (see Section 2.2)

**Status Codes:**
- `200` - Success
- `400` - Bad parameters

**Important:** Timeline endpoint returns **complete article content including text blocks**, no need for separate content fetch!

---

### 1.3 Article Content (Not Working)

```http
GET https://api.vc.ru/v1.9/entry/{id}
```

**Status:** ❌ Returns 404 - Use `/v2.8/timeline` instead

**Note:** The `/v1.9/entry/{id}` endpoint mentioned in `vc_parser.py` returns 404. All article content is available directly from the timeline endpoint.

---

## 2. Data Schema Documentation

### 2.1 Subsite Response Schema

```json
{
  "result": {
    "id": "integer (subsite ID)",
    "uri": "string (/username)",
    "url": "string (https://vc.ru/username)",
    "type": "integer (1=personal, 2=company)",
    "subtype": "string (personal_blog, company)",
    "name": "string (display name)",
    "nickname": "string (username)",
    "description": "string (bio)",
    "avatar": {
      "type": "image",
      "data": {
        "uuid": "string (image UUID for CDN)"
      }
    },
    "cover": "null | object",
    "badge": "string (plus, pro)",
    "created": "integer (Unix timestamp)",
    "isVerified": "boolean",
    "isCompany": "boolean",
    "isPlus": "boolean",
    "isPro": "boolean",
    "rating": "integer (karma score)",
    "contacts": {
      "site": "null | string",
      "email": "null | string"
    },
    "counters": {
      "subscribers": "integer",
      "posts": "integer"
    },
    "achievements": ["array"],
    "category": "null | string",
    "lastModificationDate": "integer (Unix timestamp)"
  }
}
```

**Key Fields:**
- `id` - Use this for `/v2.8/timeline` requests
- `uri` - Username for URLs
- `type` - 1 = personal, 2 = company
- `counters.subscribers` - Follower count

---

### 2.2 Timeline Response Schema

```json
{
  "message": "string",
  "result": {
    "items": [
      {
        "type": "entry",
        "data": {
          "id": "integer (article ID)",
          "customUri": "null | string",
          "subsiteId": "integer",
          "title": "string (article title)",
          "date": "integer (Unix timestamp)",
          "dateModified": "integer (Unix timestamp)",
          "blocks": ["array of content blocks"],
          "summaryContent": "null | string",
          "isExistSummaryContent": "boolean",
          "counters": {
            "comments": "integer",
            "favorites": "integer",
            "reposts": "integer",
            "views": "integer",
            "hits": "integer",
            "reads": "null | integer",
            "online": "integer"
          },
          "isCommentsEnabled": "boolean",
          "isLikesEnabled": "boolean",
          "isPublished": "boolean",
          "url": "string (full article URL)",
          "likes": {
            "counterLikes": "integer",
            "counterDislikes": "null | integer",
            "isLiked": "integer (0/1/-1)"
          },
          "author": {
            "id": "integer",
            "name": "string",
            "nickname": "string",
            "uri": "string (/username)",
            "avatar": {"object"}
          },
          "subsite": {
            "id": "integer",
            "name": "string",
            "urlName": "string",
            "avatar": {"object"}
          },
          "tags": ["array of tag objects"],
          "leadData": {
            "image": "null | object",
            "text": "null | string"
          }
        }
      }
    ],
    "hasMore": "boolean (more articles available)"
  }
}
```

**Important:** The `data` object contains **complete article content** including all `blocks`!

---

### 2.3 Content Blocks Schema

Articles are composed of blocks with different types:

```json
"blocks": [
  {
    "type": "text",
    "data": {
      "text": "string (HTML or plain text)"
    }
  },
  {
    "type": "header",
    "data": {
      "text": "string (header text)",
      "level": "integer (1-6)"
    }
  },
  {
    "type": "media",
    "cover": "boolean",
    "data": {
      "items": [
        {
          "title": "string",
          "image": {
            "type": "image",
            "data": {
              "uuid": "string (CDN UUID)",
              "width": "integer",
              "height": "integer",
              "size": "integer",
              "type": "string (jpg, png, webp)",
              "color": "string (hex color)",
              "base64preview": "string (base64 preview)"
            }
          }
        }
      ]
    }
  },
  {
    "type": "image",
    "data": {
      "items": [{"similar to media"}]
    }
  },
  {
    "type": "quote",
    "data": {
      "text": "string (quote text)"
    }
  }
]
```

**Block Types:**
| Type | Description |
|------|-------------|
| `text` | Paragraph text (HTML or plain) |
| `header` | Heading (level 1-6) |
| `media` | Image/gallery |
| `image` | Embedded image |
| `quote` | Blockquote |
| `list` | Ordered/unordered list |
| `code` | Code block |
| `embed` | Embedded content (YouTube, etc.) |

---

## 3. Media & Images

### 3.1 Image CDN

VC.ru uses `leonardo.osnova.io` CDN for image hosting:

```
https://leonardo.osnova.io/{uuid}/
```

**Image URL Construction:**
```
https://leonardo.osnova.io/{uuid}/-/format/{format}/
```

**Formats:**
- `webp` - WebP format
- `jpg` - JPEG format
- `png` - PNG format

**Example:**
```
UUID: a29f5a04-1b95-5b5e-9f9b-585d40c4de96
URL: https://leonardo.osnova.io/a29f5a04-1b95-5b5e-9f9b-585d40c4de96/
```

### 3.2 Extracting Images

From article blocks:

**Media blocks:**
```python
for block in blocks:
    if block['type'] == 'media':
        for item in block['data']['items']:
            uuid = item['image']['data']['uuid']
            url = f"https://leonardo.osnova.io/{uuid}/"
```

**Base64 Preview:**
Each image includes `base64preview` field with small preview image (~2KB).

---

## 4. Rate Limiting & Best Practices

### 4.1 Rate Limiting

No explicit rate limit headers found. Recommended delays:

| Operation | Recommended Delay |
|-----------|-------------------|
| Timeline requests | 0.5 - 1 second |
| Image downloads | 0.3 seconds |
| Bulk operations | 1 second minimum |

### 4.2 Headers

```http
User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36
Accept: application/json
```

---

## 5. Examples & Use Cases

### 5.1 Get All Articles from User

```python
import requests
import time

BASE = "https://api.vc.ru"

def get_all_articles(subsite_uri, limit=50):
    # Step 1: Get subsite info
    subsite_resp = requests.get(f"{BASE}/v2.7/subsite", params={
        'uri': subsite_uri,
        'markdown': 'false'
    })
    subsite_id = subsite_resp.json()['result']['id']

    # Step 2: Get articles
    all_articles = []
    last_id = None

    while len(all_articles) < limit:
        params = {
            'subsitesIds': subsite_id,
            'sorting': 'new',
            'markdown': 'false'
        }
        if last_id:
            params['lastId'] = last_id

        resp = requests.get(f"{BASE}/v2.8/timeline", params=params)
        data = resp.json()['result']

        items = [i for i in data['items'] if i['type'] == 'entry']
        if not items:
            break

        for item in items:
            all_articles.append(item['data'])
            last_id = item['data']['id']

        if not data['hasMore']:
            break

        time.sleep(0.5)

    return all_articles[:limit]

# Usage
articles = get_all_articles('artem', limit=20)
print(f"Found {len(articles)} articles")
```

### 5.2 Extract Text Content

```python
def extract_text_from_blocks(blocks):
    """Extract plain text from article blocks"""
    text_parts = []

    for block in blocks:
        block_type = block['type']
        data = block['data']

        if block_type == 'text':
            text_parts.append(data['text'])
        elif block_type == 'header':
            level = data.get('level', 2)
            text_parts.append('#' * level + ' ' + data['text'])
        elif block_type == 'quote':
            text_parts.append('> ' + data['text'])

    return '\n\n'.join(text_parts)
```

### 5.3 Download Images

```python
def download_images(article_data, output_dir):
    """Download all images from article"""
    import requests
    from pathlib import Path

    output_dir = Path(output_dir)
    output_dir.mkdir(parents=True, exist_ok=True)

    blocks = article_data.get('blocks', [])
    downloaded = []

    for block in blocks:
        if block['type'] in ['media', 'image']:
            items = block['data'].get('items', [])
            for item in items:
                uuid = item['image']['data']['uuid']
                url = f"https://leonardo.osnova.io/{uuid}/"

                # Try WebP first, fallback to JPG
                for fmt in ['webp', 'jpg']:
                    img_url = f"{url}/-/format/{fmt}/"
                    try:
                        resp = requests.get(img_url, timeout=10)
                        if resp.status_code == 200:
                            filename = f"{uuid}.{fmt}"
                            filepath = output_dir / filename
                            with open(filepath, 'wb') as f:
                                f.write(resp.content)
                            downloaded.append(str(filepath))
                            break
                    except:
                        continue

    return downloaded
```

### 5.4 Convert to Markdown

```python
def convert_to_markdown(article_data):
    """Convert VC.ru article to Markdown"""
    md = f"# {article_data['title']}\n\n"
    md += f"**Author:** {article_data['author']['name']}\n"
    md += f"**Date:** {article_data['date']}\n"
    md += f"**URL:** {article_data['url']}\n\n"
    md += "---\n\n"

    for block in article_data['blocks']:
        if block['type'] == 'text':
            md += block['data']['text'] + '\n\n'
        elif block['type'] == 'header':
            level = block['data'].get('level', 2)
            md += '#' * level + ' ' + block['data']['text'] + '\n\n'
        elif block['type'] == 'quote':
            md += '> ' + block['data']['text'] + '\n\n'

    return md
```

---

## 6. Comparison: VC.ru vs Habr

| Feature | VC.ru | Habr |
|---------|-------|------|
| **Base URL** | `api.vc.ru` | `habr.com/kek/v2` |
| **User info** | `/v2.7/subsite` | Not available |
| **Articles list** | `/v2.8/timeline` | `/articles` |
| **Full content** | ✅ In timeline | ❌ Separate request |
| **Pagination** | `lastId` | `page` + `perPage` |
| **Sorting** | 5 options | 1 option (`sort=all`) |
| **Images** | UUID-based CDN | Direct URLs |
| **Rate limits** | Unknown | Unknown |
| **API versions** | Multiple (v1.9, v2.7, v2.8) | Single (v2) |

---

## 7. Known Limitations

### 7.1 Endpoints

| Expected | Status | Notes |
|----------|--------|-------|
| `/v1.9/entry/{id}` | ❌ 404 | Use timeline instead |
| Comments endpoint | Not tested | Unknown availability |
| Search endpoint | Not found | No API search |
| Feed endpoint | Not found | No global feed |

### 7.2 Content Limitations

- No markdown export (must parse HTML blocks)
- No article text search
- No filtering by date range
- No tag-based filtering
- Pagination via `lastId` only (no page numbers)

### 7.3 Media Limitations

- Images require UUID construction
- No direct high-res URL
- Base64 previews are small (~2KB)

---

## 8. Data Export Formats

### 8.1 JSON Export

Full article includes:
- All metadata (title, date, author, counters)
- Complete `blocks` array
- Tags and subsite info
- Likes and counters

### 8.2 Markdown Export

Manual conversion required:
- Parse block types
- Convert `text` blocks (may contain HTML)
- Convert `header` blocks
- Convert `quote` blocks
- Link images via UUID

### 8.3 CSV Export (Metadata)

Recommended columns:

| Column | Source Field |
|--------|--------------|
| `article_id` | `id` |
| `title` | `title` |
| `author_name` | `author.name` |
| `author_uri` | `author.nickname` |
| `date_published` | `date` (convert from Unix) |
| `url` | `url` |
| `views` | `counters.views` |
| `comments` | `counters.comments` |
| `favorites` | `counters.favorites` |
| `likes` | `likes.counterLikes` |
| `blocks_count` | `len(blocks)` |
| `has_media` | check for media/image blocks |

---

## 9. Sample Data

**Location:** `/home/mattew/SKD/api-experiments/data/samples/vc/`

**Available Files:**
- `subsite_artem.json` - User information
- `timeline_new.json` - Articles (newest sorting)
- `timeline_hotness.json` - Articles (hotness sorting)

---

## 10. Quick Reference

### Base URLs

```
Production: https://api.vc.ru
Image CDN: https://leonardo.osnova.io/{uuid}/
```

### Working Endpoints

```
GET /v2.7/subsite              # User/company info
GET /v2.8/timeline             # Articles (with full content)
```

### Standard Parameters

```
uri={username}                  # For subsite lookup
subsitesIds={id}               # For timeline
sorting={new|hotness|day|week|month}  # For sorting
markdown={false}               # Return JSON (not markdown)
lastId={id}                    # For pagination
```

### Article Structure

```
Timeline Item
├── type = "entry"
└── data
    ├── id (article ID)
    ├── title
    ├── date (Unix timestamp)
    ├── blocks[] (FULL CONTENT!)
    ├── counters
    │   ├── views
    │   ├── comments
    │   ├── favorites
    │   └── reposts
    ├── author
    └── url
```

---

**Document Version:** 1.0
**Last Updated:** 2026-01-09
**API Versions:** v1.9, v2.7, v2.8
