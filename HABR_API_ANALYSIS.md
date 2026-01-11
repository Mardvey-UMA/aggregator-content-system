# Habr.com Internal API Analysis

**Version:** kek/v2
**Base URL:** `https://habr.com/kek/v2`
**Analysis Date:** 2026-01-08
**Document Version:** 1.2
**Status:** Phase 1 Complete - All Article & Hub Endpoints Discovered

---

## Executive Summary

This document provides comprehensive analysis of Habr.com's internal API (`/kek/v2`). The API is **undocumented** and may change without notice. All endpoints discovered use **query parameters** for filtering rather than RESTful path parameters.

### Key Findings

| Endpoint Pattern | Status | Notes |
|-----------------|--------|-------|
| `/articles/{id}` | ✅ Working | Returns full article with HTML content |
| `/articles` (filtered) | ✅ Working | Filters via query params: `user`, `company`, **`hub`** |
| `/articles/{id}/comments` | ✅ Working | Nested comments with threading |
| `/news/context` (hub news) | ✅ Working | Get news by hub via `context_hub_alias` |
| `/hubs/{alias}/articles` | ❌ Not Available | Use `/articles?hub={alias}&sort=all` |
| `/companies/{alias}/articles` | ❌ Not Available | Use `/articles?company={alias}` |
| `/feed` | ❌ Not Available | Use `/articles` without filters |

---

## 1. API Endpoints Reference

### 1.1 Single Article

```http
GET /kek/v2/articles/{id}
```

**Parameters:**
- `id` (path) - Article ID (string or integer)
- `fl` (query) - Language filter (default: `ru`)
- `hl` (query) - Language setting (default: `ru`)

**Example Request:**
```bash
curl "https://habr.com/kek/v2/articles/945816?fl=ru&hl=ru" \
  -H "User-Agent: Mozilla/5.0"
```

**Response:** Full article object (see Section 2.1)

**Status Codes:**
- `200` - Success
- `404` - Article not found or wrong post type (e.g., trying to fetch a post as article)

---

### 1.2 Article List (Filtered)

```http
GET /kek/v2/articles
```

**Query Parameters:**

| Parameter | Type | Required | Description | Example |
|-----------|------|----------|-------------|---------|
| `user` | string | No* | Filter by user alias (login) | `flancer` |
| `company` | string | No* | Filter by company alias | `ruvds` |
| `hub` | string | No* | Filter by hub alias | `python`, `javascript` |
| `sort` | string | **Yes for hub** | Sort order (required for hub) | `all` |
| `page` | integer | No | Page number (default: 1) | `1` |
| `perPage` | integer | No | Items per page (default: 20) | `20` |
| `fl` | string | Yes | Language filter | `ru` |
| `hl` | string | Yes | Language setting | `ru` |

*At least one filter (`user`, `company`, or `hub`) is required for `/articles` endpoint. **IMPORTANT**: When using `hub` parameter, `sort=all` is **required**.

**Example Requests:**

```bash
# User articles
curl "https://habr.com/kek/v2/articles?fl=ru&hl=ru&user=flancer&page=1&perPage=20"

# Company articles
curl "https://habr.com/kek/v2/articles?fl=ru&hl=ru&company=ruvds&page=1&perPage=20"

# Hub articles (NEW!)
curl "https://habr.com/kek/v2/articles?fl=ru&hl=ru&hub=python&sort=all&page=1&perPage=20"
```

**Response:** Article list object (see Section 2.2)

**Status Codes:**
- `200` - Success
- `400` - Bad Request (missing filter or invalid URL)
- `404` - Resource not found

---

### 1.3 Article Comments

```http
GET /kek/v2/articles/{id}/comments
GET /kek/v2/articles/{id}/comments/
```

**Parameters:**
- `id` (path) - Article ID
- `fl` (query) - Language filter
- `hl` (query) - Language setting

**Example Request:**
```bash
curl "https://habr.com/kek/v2/articles/945816/comments?fl=ru&hl=ru"
```

**Response:** Comments object with threading (see Section 2.3)

**Status Codes:**
- `200` - Success
- `404` - Article not found

---

### 1.4 Hub News (by Context)

```http
GET /kek/v2/news/context
```

**Query Parameters:**

| Parameter | Type | Required | Description | Example |
|-----------|------|----------|-------------|---------|
| `context_hub_alias` | string | Yes | Hub alias to filter news by | `python`, `javascript`, `artificial_intelligence` |
| `selection` | string | Yes | Sort order (only `date` works) | `date` |
| `extend_context` | boolean | No | Extend context info | `false` |
| `per_page` | integer | No | Items per page (default: 5) | `5`, `10`, `20` |
| `fl` | string | Yes | Language filter | `ru` |
| `hl` | string | Yes | Language setting | `ru` |

**Important Notes:**
- This endpoint returns **news items** (`postType: "news"`), not regular articles
- The `selection` parameter **only accepts `date`** as value (tested: `all`, `interesting`, `weekly` return 422 error)
- Response contains `newsIds` and `newsRefs` (not `articleIds`/`articleRefs`)
- Pagination available via `pagesCount` field

**Example Request:**
```bash
# Get Python hub news
curl "https://habr.com/kek/v2/news/context?fl=ru&hl=ru&context_hub_alias=python&selection=date&extend_context=false&per_page=10"

# Get JavaScript hub news
curl "https://habr.com/kek/v2/news/context?fl=ru&hl=ru&context_hub_alias=javascript&selection=date&per_page=20"
```

**Response:** News list object (see Section 2.4)

**Status Codes:**
- `200` - Success
- `422` - Unprocessable Entity (invalid `selection` value)

**Common Hub Aliases:**
| Alias | Title |
|-------|-------|
| `python` | Python |
| `javascript` | JavaScript |
| `programming` | Программирование |
| `artificial_intelligence` | Искусственный интеллект |
| `open_source` | Open source |
| `linux_dev` | Linux |
| `webdev` | Веб-разработка |
| `django` | Django |
| `github` | GitHub |

---

## 2. Data Schema Documentation

### 2.1 Single Article Response Schema

```json
{
  "id": "string (article ID)",
  "timePublished": "ISO 8601 datetime",
  "isCorporative": "boolean",
  "lang": "string (language code: ru, en)",
  "titleHtml": "string (HTML formatted title)",
  "leadData": {
    "textHtml": "string (article preview/summary in HTML)",
    "imageUrl": "string (URL to cover image)",
    "buttonTextHtml": "string (CTA button text)",
    "image": {
      "url": "string",
      "fit": "string (cover, contain, etc.)",
      "positionY": "number (0-100)",
      "positionX": "number (0-100)"
    }
  },
  "editorVersion": "string",
  "postType": "string (article, post, etc.)",
  "postLabels": "array",
  "author": {
    "id": "string (user ID)",
    "alias": "string (username/login)",
    "fullname": "string (display name)",
    "avatarUrl": "string (URL to avatar)",
    "speciality": "string (user tagline)",
    "scoreStats": {
      "score": "number (karma score)",
      "votesCount": "number"
    },
    "rating": "number (user rating)",
    "contacts": "array",
    "paymentDetails": {
      "paymentYandexMoney": "null | string",
      "paymentPayPalMe": "null | string",
      "paymentWebmoney": "null | string"
    }
  },
  "statistics": {
    "commentsCount": "integer",
    "favoritesCount": "integer (bookmarks)",
    "readingCount": "integer (views)",
    "score": "integer (vote score)",
    "votesCount": "integer",
    "votesCountPlus": "integer",
    "votesCountMinus": "integer",
    "reach": "integer",
    "readers": "integer"
  },
  "hubs": [
    {
      "id": "string",
      "alias": "string (URL-friendly name)",
      "type": "string (collective, corporative)",
      "title": "string",
      "titleHtml": "string (HTML formatted)",
      "isProfiled": "boolean",
      "relatedData": "null"
    }
  ],
  "flows": [
    {
      "id": "string",
      "alias": "string (flow identifier)",
      "title": "string",
      "titleHtml": "string"
    }
  ],
  "relatedData": {
    "vote": "null | object",
    "unreadCommentsCount": "integer",
    "bookmarked": "boolean",
    "canComment": "boolean",
    "canEdit": "boolean",
    "canViewVotes": "boolean",
    "votePlus": {
      "canVote": "boolean",
      "isChargeEnough": "boolean",
      "isKarmaEnough": "boolean",
      "isVotingOver": "boolean",
      "isPublicationLimitEnough": "boolean"
    },
    "voteMinus": {
      "canVote": "boolean",
      "isChargeEnough": "boolean",
      "isKarmaEnough": "boolean",
      "isVotingOver": "boolean",
      "isPublicationLimitEnough": "boolean"
    },
    "canModerateComments": "boolean",
    "trackerSubscribed": "boolean",
    "emailSubscribed": "boolean"
  },
  "textHtml": "string (full article content in HTML)",
  "tags": [
    {
      "titleHtml": "string (tag name in HTML)"
    }
  ],
  "metadata": {
    "stylesUrls": "array",
    "scriptUrls": "array",
    "shareImageUrl": "string",
    "shareImageWidth": "integer",
    "shareImageHeight": "integer",
    "vkShareImageUrl": "string",
    "schemaJsonLd": "string (JSON-LD structured data)",
    "metaDescription": "string (SEO description)",
    "mainImageUrl": "null | string",
    "amp": "boolean",
    "customTrackerLinks": "array"
  },
  "polls": "array",
  "commentsEnabled": {
    "status": "boolean",
    "reason": "null | string"
  },
  "rulesRemindEnabled": "boolean",
  "votesEnabled": "boolean",
  "status": "string (published, draft, etc.)",
  "plannedPublishTime": "null | ISO 8601 datetime",
  "checked": "null | boolean",
  "hasPinnedComments": "boolean",
  "format": "null | string (opinion, tutorial, etc.)",
  "banner": "null | object",
  "readingTime": "integer (minutes)",
  "complexity": "null | string (low, medium, high)",
  "isEditorial": "boolean",
  "flowNew": {
    "id": "string",
    "title": "string",
    "alias": "string"
  }
}
```

**Required Fields:**
- `id`
- `timePublished`
- `titleHtml`
- `postType`

**Optional Fields:**
- `complexity` (can be `null`)
- `format` (can be `null`)
- `plannedPublishTime` (can be `null`)

---

### 2.2 Article List Response Schema

```json
{
  "pagesCount": "integer (total pages)",
  "allowedFeatures": {
    "isTestTargetAllow": "boolean"
  },
  "publicationRefs": {
    "{article_id}": {
      // Full article object (same schema as 2.1, but without textHtml)
      "id": "string",
      "timePublished": "ISO 8601 datetime",
      "isCorporative": "boolean",
      "lang": "string",
      "titleHtml": "string",
      "editorVersion": "string",
      "postType": "string",
      "publicationType": "string",
      "postLabels": "array",
      "author": { /* author object */ },
      "statistics": { /* statistics object */ },
      "hubs": [ /* hub objects */ ],
      "flows": "null | array",
      "relatedData": { /* related data object */ },
      "leadData": { /* lead data with preview */ },
      "status": "string",
      "format": "null | string",
      "readingTime": "integer",
      "complexity": "null | string",
      "flowNew": { /* flow object */ },
      "tags": [ /* tag objects */ ]
    }
  },
  "publicationIds": [
    "string (article ID)",
    "string (article ID)",
    // ... more IDs
  ]
}
```

**Note:** The `publicationRefs` object contains article metadata but **NOT** the full `textHtml` content. To get full article content, you must make a separate request to `/articles/{id}`.

---

### 2.3 Article Comments Response Schema

```json
{
  "comments": {
    "{comment_id}": {
      "id": "string (comment ID)",
      "parentId": "null | string (parent comment ID)",
      "level": "integer (nesting depth: 0, 1, 2...)",
      "timePublished": "ISO 8601 datetime",
      "timeChanged": "ISO 8601 datetime",
      "isSuspended": "boolean",
      "status": "string (published, etc.)",
      "score": "integer (vote score)",
      "votesCount": "integer",
      "message": "string (HTML formatted comment text)",
      "editorVersion": "integer",
      "author": {
        "id": "string",
        "alias": "string (username)",
        "fullname": "null | string",
        "avatarUrl": "null | string",
        "speciality": "null | string"
      },
      "isAuthor": "boolean",
      "isPostAuthor": "boolean (true if comment author = article author)",
      "isNew": "boolean",
      "isFavorite": "boolean",
      "isCanEdit": "boolean",
      "timeEditAllowedTill": "null | ISO 8601 datetime",
      "children": [
        "string (child comment ID)",
        // ... more child IDs
      ],
      "vote": {
        "value": "null | number",
        "isCanVote": "boolean"
      },
      "votePlus": "null",
      "voteMinus": "null",
      "isPinned": "boolean",
      "isPublicationAuthor": "boolean"
    }
  },
  "moderated": {},
  "threads": [
    {
      "id": "string (root comment ID)",
      "count": "integer (number of replies)",
      "lastCommentId": "string",
      "lastCommentTimePublished": "ISO 8601 datetime"
    }
  ],
  "commentAccess": {
    "canComment": "boolean",
    "reason": "null | string"
  },
  "lastCommentTimestamp": "integer (Unix timestamp)",
  "pinnedCommentIds": "array of strings",
  "cacheKey": "string"
}
```

**Comment Threading:**
- Comments are organized as a tree structure
- `level` indicates nesting depth (0 = top-level)
- `parentId` is `null` for top-level comments
- `children` array contains IDs of direct replies
- Traverse recursively to build full comment tree

---

### 2.4 Hub News Response Schema

```json
{
  "newsIds": [
    "string (news ID)",
    "string (news ID)",
    // ... more IDs
  ],
  "newsRefs": {
    "{news_id}": {
      // Same structure as article (see 2.1), but:
      "id": "string (news ID)",
      "postType": "news",
      "publicationType": "news",
      // Note: No textHtml field in news list responses
      // ... other fields same as article
    }
  },
  "pagesCount": "integer (total pages)"
}
```

**Key Differences from Article List (Section 2.2):**
| Field | Articles | News |
|-------|----------|------|
| ID list | `articleIds` | `newsIds` |
| Object refs | `articleRefs` | `newsRefs` |
| Post type | `article` | `news` |
| Full content | Available via `/articles/{id}` | Use `/articles/{id}` (news IDs work too) |

**Note:** News items use the same `/articles/{id}` endpoint to fetch full content. The `postType` field will be `"news"` instead of `"article"`.

---

## 3. Rate Limiting & Best Practices

### 3.1 Discovered Headers

| Header | Description |
|--------|-------------|
| `X-Request-Id` | Unique request identifier |
| `X-Request-Geoip-Country-Code` | Client country code |
| `X-Request-Detected-Device` | Detected device type (desktop/mobile) |
| `X-Feature-sc` | Feature flag status |
| `X-Feature-Sc-Split` | A/B testing split variant |

**Note:** No explicit rate limit headers (`X-RateLimit-*`) are present. Rate limiting appears to be enforced server-side without client notification.

### 3.2 Recommended Delays

Based on testing:

| Operation | Recommended Delay |
|-----------|-------------------|
| Between article list requests | 0.5 - 1 second |
| Between single article requests | 0.3 - 0.5 seconds |
| Between comments requests | 0.3 - 0.5 seconds |
| Bulk downloads | 1 second minimum |

**Warning:** Aggressive polling may result in IP bans or temporary throttling.

### 3.3 Required Headers

```http
User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36
Accept: application/json
```

**Optional but Recommended:**
```http
Accept-Language: ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7
```

---

## 4. Examples & Use Cases

### 4.1 Download All Articles from a User

```python
import requests
import time

BASE = "https://habr.com/kek/v2"

def get_all_user_articles(username, per_page=20):
    """Fetch all article IDs for a user"""
    all_ids = []
    page = 1

    while True:
        params = {
            'fl': 'ru', 'hl': 'ru',
            'user': username,
            'page': page,
            'perPage': per_page
        }

        response = requests.get(f"{BASE}/articles", params=params)
        data = response.json()

        ids = data.get('publicationIds', [])
        if not ids:
            break

        all_ids.extend(ids)

        if page >= data.get('pagesCount', 0):
            break

        page += 1
        time.sleep(0.5)

    return all_ids

# Usage
article_ids = get_all_user_articles('flancer')
print(f"Found {len(article_ids)} articles")
```

### 4.2 Get Article with Full Content

```python
def get_article_full(article_id):
    """Fetch complete article with HTML content"""
    params = {'fl': 'ru', 'hl': 'ru'}
    response = requests.get(f"{BASE}/articles/{article_id}", params=params)

    if response.status_code == 200:
        return response.json()
    return None

# Usage
article = get_article_full('945816')
if article:
    print(f"Title: {article['titleHtml']}")
    print(f"Reading time: {article['readingTime']} min")
    print(f"Full HTML length: {len(article['textHtml'])} chars")
```

### 4.3 Extract Comments Thread

```python
def get_comments_tree(article_id):
    """Fetch comments with threading structure"""
    params = {'fl': 'ru', 'hl': 'ru'}
    response = requests.get(f"{BASE}/articles/{article_id}/comments", params=params)

    if response.status_code == 200:
        data = response.json()
        return data['comments']
    return None

def print_comment_tree(comments, comment_id, level=0):
    """Recursively print comment tree"""
    comment = comments.get(str(comment_id))
    if not comment:
        return

    indent = "  " * level
    author = comment['author']['alias'] or 'Anonymous'
    text = comment['message'].replace('<', '&lt;')[:100]
    score = comment['score']

    print(f"{indent}[{score}] {author}: {text}...")

    for child_id in comment.get('children', []):
        print_comment_tree(comments, child_id, level + 1)

# Usage
comments = get_comments_tree('945816')
if comments:
    # Find top-level comments
    for cid, comment in comments.items():
        if comment['level'] == 0:
            print_comment_tree(comments, cid)
```

### 4.4 Monitor Company Blog for New Articles

```python
def get_company_articles(company_alias, page=1, per_page=20):
    """Fetch articles from a company blog"""
    params = {
        'fl': 'ru', 'hl': 'ru',
        'company': company_alias,
        'page': page,
        'perPage': per_page
    }

    response = requests.get(f"{BASE}/articles", params=params)

    if response.status_code == 200:
        return response.json()
    return None

# Usage - Get latest from RUVDS
ruvds_articles = get_company_articles('ruvds', per_page=10)
if ruvds_articles:
    for aid in ruvds_articles['publicationIds']:
        article_ref = ruvds_articles['publicationRefs'][aid]
        print(f"[{aid}] {article_ref['titleHtml']}")
        print(f"    Published: {article_ref['timePublished']}")
        print(f"    Stats: {article_ref['statistics']['readingCount']} views")
```

### 4.5 Get Hub News

```python
def get_hub_news(hub_alias, per_page=20):
    """Fetch news from a specific hub"""
    params = {
        'fl': 'ru',
        'hl': 'ru',
        'context_hub_alias': hub_alias,
        'selection': 'date',
        'extend_context': 'false',
        'per_page': per_page
    }

    response = requests.get(f"{BASE}/news/context", params=params)

    if response.status_code == 200:
        return response.json()
    return None

# Usage - Get latest Python hub news
python_news = get_hub_news('python', per_page=10)
if python_news:
    for nid in python_news['newsIds']:
        news_ref = python_news['newsRefs'][nid]
        print(f"[{nid}] {news_ref['titleHtml']}")
        print(f"    Published: {news_ref['timePublished']}")
        print(f"    Author: {news_ref['author']['alias']}")
        print(f"    Hubs: {[h['title'] for h in news_ref['hubs']]}")
```

### 4.6 Get All Hub News (Paginated)

```python
def get_all_hub_news(hub_alias, max_pages=None):
    """Fetch all news from a hub (with pagination)"""
    all_news = []
    page = 1

    while True:
        params = {
            'fl': 'ru',
            'hl': 'ru',
            'context_hub_alias': hub_alias,
            'selection': 'date',
            'extend_context': 'false',
            'per_page': 20
        }

        response = requests.get(f"{BASE}/news/context", params=params)
        data = response.json()

        news_ids = data.get('newsIds', [])
        if not news_ids:
            break

        all_news.extend(news_ids)

        # Check if we've reached the last page
        pages_count = data.get('pagesCount', 0)
        if page >= pages_count:
            break

        if max_pages and page >= max_pages:
            break

        page += 1
        time.sleep(0.5)

    return all_news

# Usage - Get all Python hub news (max 5 pages for testing)
news_ids = get_all_hub_news('python', max_pages=5)
print(f"Found {len(news_ids)} news items")
```

### 4.7 Get Hub Articles

```python
def get_hub_articles(hub_alias, page=1, per_page=20):
    """Fetch articles from a specific hub"""
    params = {
        'fl': 'ru',
        'hl': 'ru',
        'hub': hub_alias,
        'sort': 'all',  # REQUIRED for hub filtering!
        'page': page,
        'perPage': per_page
    }

    response = requests.get(f"{BASE}/articles", params=params)

    if response.status_code == 200:
        return response.json()
    return None

# Usage - Get latest Python hub articles
python_articles = get_hub_articles('python', page=1, per_page=10)
if python_articles:
    for aid in python_articles['publicationIds']:
        article_ref = python_articles['publicationRefs'][aid]
        print(f"[{aid}] {article_ref['titleHtml']}")
        print(f"    Published: {article_ref['timePublished']}")
        print(f"    Author: {article_ref['author']['alias']}")
        print(f"    Reading time: {article_ref.get('readingTime', 'N/A')} min")
```

### 4.8 Get All Hub Articles (Paginated)

```python
def get_all_hub_articles(hub_alias, max_pages=None, per_page=20):
    """Fetch all articles from a hub (with pagination)"""
    all_articles = []
    page = 1

    while True:
        params = {
            'fl': 'ru',
            'hl': 'ru',
            'hub': hub_alias,
            'sort': 'all',  # REQUIRED!
            'page': page,
            'perPage': per_page
        }

        response = requests.get(f"{BASE}/articles", params=params)
        data = response.json()

        article_ids = data.get('publicationIds', [])
        if not article_ids:
            break

        all_articles.extend(article_ids)

        # Check if we've reached the last page
        pages_count = data.get('pagesCount', 0)
        if page >= pages_count:
            break

        if max_pages and page >= max_pages:
            break

        page += 1
        time.sleep(0.5)

    return all_articles

# Usage - Get all Python hub articles (max 3 pages for testing)
article_ids = get_all_hub_articles('python', max_pages=3)
print(f"Found {len(article_ids)} articles")
```

---

## 5. Known Limitations

### 5.1 Unavailable Endpoints

The following endpoints **do not exist** in the v2 API:

| Expected Endpoint | Status | Alternative |
|-------------------|--------|-------------|
| `/feed` | ❌ 404 | Use `/articles` with appropriate filters |
| `/hubs/{alias}/articles` | ✅ Working | Use `/articles?hub={alias}&sort=all` |
| `/hubs/{alias}/articles` (without sort) | ❌ 404 | Must include `sort=all` parameter |
| `/companies/{alias}/articles` | ❌ 404 | Use `/articles?company={alias}` |
| `/users/{login}/articles` | ❌ 404 | Use `/articles?user={login}` |
| `/users/{login}` | ❌ 404 | User profile not available via API |
| `/users/{login}/profile` | ❌ 404 | User profile not available via API |
| `/articles/{id}/related` | ❌ Not tested | Unknown availability |

### 5.2 Pagination Limitations

- Maximum `perPage` value: **20** (tested, higher values may be rejected)
- Some users/companies have hundreds of pages
- `pagesCount` field provides total page count

### 5.3 Content Limitations

- **`textHtml` is missing** from list responses - must fetch each article individually
- **No `textMarkdown` field** - only HTML content available
- **Hub filtering requires `sort=all`** - hub filter only works with `sort=all` parameter
- **Hub sort options limited** - only `sort=all` works; `date`, `rating`, etc. return 404
- **No filtering by:** date range, tags, flows, complexity
- **No sorting options** (except `sort=all` for hubs) - default order for other filters

### 5.4 Authentication

All tested endpoints work **without authentication**. Authenticated requests may provide additional fields in `relatedData` (e.g., `canEdit`, `canComment`).

---

## 6. Field Type Reference

### 6.1 Publication Types (`postType` / `publicationType`)

| Value | Description |
|-------|-------------|
| `article` | Standard article |
| `post` | Blog post (may not be fetchable via `/articles/{id}`) |
| `news` | News item |
| `tutorial` | Tutorial |

**Note:** Attempting to fetch a `post` type via `/articles/{id}` returns error:
```json
{"httpCode": 404, "message": "Не совпадает тип публикации", "data": {"type": "post"}, "errorCode": "POST_TYPE_MISMATCH"}
```

### 6.2 Article Formats (`format`)

| Value | Description |
|-------|-------------|
| `opinion` | Opinion piece |
| `tutorial` | Tutorial |
| `null` | No specific format |

### 6.3 Complexity Levels (`complexity`)

| Value | Description |
|-------|-------------|
| `low` | Beginner friendly |
| `medium` | Intermediate |
| `high` | Advanced |
| `null` | Not specified |

### 6.4 Article Status (`status`)

| Value | Description |
|-------|-------------|
| `published` | Published and visible |
| `draft` | Draft (not public) |

### 6.5 Hub Types (`hubs[].type`)

| Value | Description |
|-------|-------------|
| `collective` | Community hub |
| `corporative` | Company blog |

---

## 7. Data Export Formats

### 7.1 JSON Export (Recommended)

Full article export includes all metadata and HTML content.

**Sample:**
```json
{
  "id": "945816",
  "title": "ADSM: границы возможностей Моделей",
  "author": "flancer",
  "published": "2025-09-10T18:09:59+00:00",
  "reading_time": 7,
  "hubs": ["Искусственный интеллект"],
  "tags": ["adsm", "искусственный интеллект", "llm"],
  "statistics": {
    "views": 3534,
    "votes": 8,
    "score": -2,
    "comments": 3,
    "bookmarks": 11
  },
  "text_html": "<div>...</div>"
}
```

### 7.2 CSV Export (For Analysis)

Recommended columns for spreadsheet analysis:

| Column | Source Field |
|--------|--------------|
| `article_id` | `id` |
| `title` | `titleHtml` (strip HTML) |
| `author_alias` | `author.alias` |
| `author_fullname` | `author.fullname` |
| `published_date` | `timePublished` |
| `reading_time` | `readingTime` |
| `complexity` | `complexity` |
| `language` | `lang` |
| `format` | `format` |
| `views` | `statistics.readingCount` |
| `score` | `statistics.score` |
| `comments_count` | `statistics.commentsCount` |
| `bookmarks` | `statistics.favoritesCount` |
| `hubs` | `hubs[].title` (join with `; `) |
| `tags` | `tags[].titleHtml` (join with `; `) |
| `is_corporative` | `isCorporative` |

---

## 8. Testing Summary

### 8.1 Test Results

| Test Case | Endpoint | Result | Sample File |
|-----------|----------|--------|-------------|
| Single article | `/articles/{id}` | ✅ 200 | `article_1.json` |
| Article comments | `/articles/{id}/comments` | ✅ 200 | `comments_1.json` |
| User articles | `/articles?user={login}` | ✅ 200 | `user_articles_1.json` |
| Company articles | `/articles?company={alias}` | ✅ 200 | `company_2.json` |
| Hub articles (direct) | `/hubs/{alias}/articles` | ❌ 404 | N/A |
| Feed (direct) | `/feed` | ❌ 404 | N/A |
| User profile | `/users/{login}` | ❌ 404 | N/A |

### 8.2 Sample Data Location

All sample responses saved to: `/home/mattew/SKD/api-experiments/data/samples/`

**Available files:**
- `article_1.json` - Full article with HTML content
- `comments_1.json` - Comment thread with nesting
- `user_articles_1.json` - User's article list (filtered)
- `company_2.json` - Company's article list (RUVDS)
- `articles_filtered_by_user.json` - Detailed user article list
- `hub_articles_python.json` - **NEW** Python hub articles
- `hub_articles_javascript.json` - **NEW** JavaScript hub articles
- `hub_articles_programming.json` - **NEW** Programming hub articles
- `hub_articles_artificial_intelligence.json` - **NEW** AI hub articles
- `hub_python_no_sort.json` - Hub endpoint without sort (404 error)
- `hub_python_sort_all.json` - Hub with sort=all (works)
- `hub_default.json` - Hub news (Python hub)
- `hub_python.json` - Python hub news samples
- `test_results_summary.json` - Test execution summary

---

## 9. Next Steps (Phase 2)

For Phase 2 implementation, the following should be developed:

1. **Python Client Class** (`habr_client.py`)
   - Rate limiting with exponential backoff
   - Session management with proper headers
   - Retry mechanism for failed requests
   - Pagination helpers

2. **Data Export Utilities**
   - JSON export with full metadata
   - Markdown conversion (HTML → MD)
   - CSV export for analysis
   - Media downloader (images from articles)

3. **Error Handling**
   - HTTP status code handling
   - JSON parsing errors
   - Network timeout handling
   - Rate limit detection

4. **Documentation**
   - API usage examples
   - Common use cases
   - Best practices guide

---

## 10. Changelog

| Date | Version | Changes |
|------|---------|---------|
| 2026-01-08 | 1.2 | **NEW** - Added `/articles?hub=` endpoint for full articles by hub |
| 2026-01-08 | 1.1 | Added `/news/context` endpoint for hub news discovery |
| 2026-01-08 | 1.0 | Initial Phase 1 analysis - Article endpoints |

---

## Appendix A: Quick Reference

### Base URLs

```
Production: https://habr.com/kek/v2
```

### Standard Parameters

```
fl=ru          # Language filter
hl=ru          # Language setting
page=1         # Page number
perPage=20     # Items per page
```

### Filter Parameters

```
user={alias}              # Filter articles by user
company={alias}           # Filter articles by company
context_hub_alias={alias} # Filter news by hub (for /news/context)
```

### Working Endpoints

```
GET /articles/{id}              # Single article
GET /articles                   # Filtered article list
GET /articles/{id}/comments     # Article comments
GET /news/context               # Hub news (by context_hub_alias)
```

---

**Document Version:** 1.2
**Last Updated:** 2026-01-08
**API Version:** kek/v2
