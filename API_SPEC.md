# 상품 상세 집계 API 명세 초안

현재 논의 중인 상품 상세 조회 명세입니다. 경로, 응답 필드, 오류 정책과 호출 제한 시간은 요구사항과 구현 결과에 따라 조정할 수 있습니다.

## 엔드포인트

| 호출 주체 | 메서드와 경로 | 조회 데이터 |
| --- | --- | --- |
| 클라이언트 | `GET /api/v1/products/{productId}/detail` | 상품 상세 집계 |
| 집계 서버 | `GET /internal/v1/products/{productId}` | 상품 기본 정보 |
| 집계 서버 | `GET /internal/v1/products/{productId}/price` | 현재 판매가 |
| 집계 서버 | `GET /internal/v1/products/{productId}/inventory` | 판매 가능 수량 |
| 집계 서버 | `GET /internal/v1/products/{productId}/reviews` | 리뷰 총 개수와 최신 리뷰 최대 5개 |

모든 요청은 경로의 `productId`만 받으며, 성공과 오류 응답은 `application/json`을 사용합니다. `productId`는 1 이상 9,223,372,036,854,775,807 이하의 정수를 선행 0 없이 표현한 값입니다. 응답에서는 JavaScript에서도 ID를 정확히 전달할 수 있도록 JSON 문자열로 반환합니다. `reviewId`도 같은 문자열 형식을 사용합니다.

## 내부 API 성공 응답

아래 응답은 모두 `200 OK`입니다. 예시에 나오는 필드는 모두 필수입니다.

### 상품 기본 정보

```json
{
  "productId": "1001",
  "name": "면 반팔 티셔츠",
  "description": "면 100% 소재의 기본 티셔츠"
}
```

`name`과 `description`은 문자열입니다. 이 API가 상품의 존재 여부를 판단합니다.

### 가격

```json
{
  "productId": "1001",
  "amount": 19900,
  "currency": "KRW"
}
```

`amount`는 원 단위의 0 이상 정수입니다. 초기 버전의 `currency`는 `KRW`입니다.

### 재고

```json
{
  "productId": "1001",
  "availableQuantity": 12
}
```

`availableQuantity`는 판매 가능한 수량이며 0 이상 정수입니다. 품절 상품은 `availableQuantity: 0`으로 응답합니다.

### 리뷰

```json
{
  "productId": "1001",
  "totalCount": 1,
  "items": [
    {
      "reviewId": "501",
      "rating": 5,
      "content": "사이즈가 잘 맞아요.",
      "createdAt": "2026-12-20T08:00:00Z"
    }
  ]
}
```

`totalCount`는 상품의 전체 리뷰 개수입니다. `items`는 `createdAt`이 최신인 순으로 최대 5개를 반환합니다. 작성 시각이 같으면 `reviewId`의 숫자 값이 큰 항목이 먼저 옵니다. `rating`은 1부터 5까지의 정수, `content`는 문자열, `createdAt`은 UTC 기준 ISO 8601 문자열입니다. 리뷰가 없으면 `totalCount: 0`과 `items: []`를 반환합니다.

리뷰 API가 목록의 정렬을 보장합니다. 개수와 목록의 조회 시점이 다를 수 있으므로 집계 서버는 `totalCount`와 목록 길이의 일치를 요구하지 않습니다. 예를 들어 총 2개에 항목이 1개인 응답도 형식이 유효하면 그대로 전달합니다.

## 집계 API 성공 응답

상품·가격·재고 응답이 성공하면 `200 OK`를 반환합니다. 최상위 `productId` 아래에 각 내부 응답의 데이터 필드를 담습니다.

```json
{
  "productId": "1001",
  "product": {
    "name": "면 반팔 티셔츠",
    "description": "면 100% 소재의 기본 티셔츠"
  },
  "price": {
    "amount": 19900,
    "currency": "KRW"
  },
  "inventory": {
    "availableQuantity": 12
  },
  "reviews": {
    "totalCount": 1,
    "items": [
      {
        "reviewId": "501",
        "rating": 5,
        "content": "사이즈가 잘 맞아요.",
        "createdAt": "2026-12-20T08:00:00Z"
      }
    ]
  },
  "reviewsStatus": "AVAILABLE"
}
```

`200` 응답에는 위 최상위 필드를 항상 포함합니다. `reviewsStatus`에 따라 클라이언트는 리뷰 영역을 다음과 같이 표시할 수 있습니다.

| `reviewsStatus` | `reviews` | 조건 |
| --- | --- | --- |
| `AVAILABLE` | 리뷰 객체 | 리뷰 조회 성공. 리뷰가 0개면 `totalCount: 0`, `items: []` |
| `TIMEOUT` | `null` | 리뷰 호출이 제한 시간을 초과하거나 리뷰 API가 `504`를 반환 |
| `UNAVAILABLE` | `null` | 연결 오류, `200`·`504` 이외의 HTTP 상태, 응답 형식 불일치 |

집계 서버는 네 API를 동시에 호출하고 `Mono.zip`으로 결과를 결합합니다. 호출 제한 시간의 초깃값은 상품·가격·재고 각각 500ms, 리뷰 1,500ms입니다. 제한 시간은 호출 시작부터 응답 본문을 읽을 때까지 적용합니다.

상품·가격·재고의 결과로 상세 요청 실패가 결정되면 집계 서버는 진행 중인 리뷰 호출을 취소하고 오류를 반환합니다.

가짜 리뷰 API에서는 세 가지 동작을 선택할 수 있습니다. 1초 후 `200`을 반환하면 집계 응답의 `reviewsStatus`는 `AVAILABLE`입니다. 1,500ms를 넘겨 응답하면 `TIMEOUT`이고, 즉시 `503`을 반환하면 `UNAVAILABLE`입니다.

## 오류 응답

내부 API와 집계 API는 같은 오류 형식을 사용합니다. 클라이언트는 `code`로 오류를 구분합니다.

```json
{
  "code": "PRODUCT_NOT_FOUND",
  "message": "상품을 찾을 수 없습니다."
}
```

### 공통 요청 오류

| 상태 | `code` | 조건 |
| --- | --- | --- |
| `404` | `ROUTE_NOT_FOUND` | 요청 경로에 대응하는 API가 없음 |
| `405` | `METHOD_NOT_ALLOWED` | 경로는 존재하지만 요청 메서드를 지원하지 않음. `Allow` 헤더에 허용하는 메서드를 반환 |

Spring이 판정한 그 밖의 요청 오류도 원래 HTTP 상태와 헤더를 유지합니다. 프레임워크의 기타 4xx 오류는 `HTTP_406`처럼 `HTTP_` 뒤에 상태 번호를 붙인 코드를 사용하고, 5xx 오류는 `INTERNAL_ERROR`를 사용합니다.

### 내부 API

| 상태 | `code` | 조건 |
| --- | --- | --- |
| `400` | `INVALID_PRODUCT_ID` | 상품 ID 형식 또는 범위 오류 |
| `404` | `PRODUCT_NOT_FOUND` | 상품 기본 정보가 없음 |
| `404` | `PRICE_NOT_FOUND` | 가격 레코드가 없음 |
| `404` | `INVENTORY_NOT_FOUND` | 재고 레코드가 없음 |
| `500` | `INTERNAL_ERROR` | 서비스에서 요청 처리 중 오류가 발생함 |
| `503` | `SERVICE_UNAVAILABLE` | 서비스가 일시적으로 응답할 수 없음. 가짜 리뷰 API에서 `503` 재현을 선택한 경우에도 반환 |

### 집계 API

| 상태 | `code` | 조건 |
| --- | --- | --- |
| `400` | `INVALID_PRODUCT_ID` | 상품 ID 형식 또는 범위 오류. 검증은 내부 API 호출 전에 수행 |
| `404` | `PRODUCT_NOT_FOUND` | 상품 API가 `PRODUCT_NOT_FOUND`로 응답 |
| `504` | `UPSTREAM_TIMEOUT` | 상품·가격·재고 중 하나가 호출 제한 시간을 초과하거나 `504`를 반환 |
| `502` | `UPSTREAM_ERROR` | 상품·가격·재고의 기타 오류. 연결 실패, 누락된 가격·재고 레코드, 응답 형식 불일치를 포함 |

빈 본문, 필수 필드 누락, 타입이나 범위 오류, 요청과 다른 `productId`는 응답 형식 불일치에 해당합니다. 필수 API에서 여러 오류가 발생하면 `404` → `504` → `502` 순으로 판정합니다. 집계 서버는 각 호출의 성공과 실패를 결과 값으로 만들어 `Mono.zip`으로 받은 뒤 이 우선순위를 적용합니다.
