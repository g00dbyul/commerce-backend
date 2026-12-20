# 커머스 백엔드 예시

상품 상세 집계의 첫 단계입니다. 집계 서버가 WebFlux `WebClient`로 네 내부 API를 동시에 호출하고, `Mono.zip`으로 결과를 조합합니다. 내부 API는 메모리에 둔 예시 데이터를 반환합니다. 요청과 응답 형식은 [API 명세 초안](API_SPEC.md)에 있습니다.

## 로컬 실행

JDK 21을 준비하고 Gradle Wrapper로 실행 JAR를 빌드합니다.

```sh
./gradlew bootJar
```

프로젝트 루트에서 다섯 명령을 각각 별도 터미널에서 실행합니다. 기본 주소는 `127.0.0.1`입니다.

| 앱 | 포트 | 실행 명령 |
| --- | ---: | --- |
| 상품 | 8081 | `java -jar product-api/build/libs/product-api.jar` |
| 가격 | 8082 | `java -jar price-api/build/libs/price-api.jar` |
| 재고 | 8083 | `java -jar inventory-api/build/libs/inventory-api.jar` |
| 리뷰 | 8084 | `java -jar review-api/build/libs/review-api.jar` |
| 집계 | 8080 | `java -jar aggregator/build/libs/aggregator.jar` |

```sh
curl -i http://127.0.0.1:8080/api/v1/products/1001/detail
```

| 상품 ID | 확인할 응답 |
| --- | --- |
| `1001` | `200`, 리뷰 1개 |
| `1002` | `200`, 판매 가능 수량 0과 빈 리뷰 목록 |
| `9999` | `404`, `PRODUCT_NOT_FOUND` |
| `01001` | `400`, `INVALID_PRODUCT_ID` |

## 리뷰 장애 재현

실행 중인 리뷰 앱을 종료한 뒤 `--commerce.reviews.mode`를 지정해 재시작하고, 집계 서버에 `1001`을 다시 요청합니다.

```sh
java -jar review-api/build/libs/review-api.jar --commerce.reviews.mode=timeout
```

| 모드 | 리뷰 API 동작 | 집계 API의 `reviewsStatus` |
| --- | --- | --- |
| `normal` (기본값) | 1초 후 `200` | `AVAILABLE` |
| `timeout` | 2초 후 `200`. 집계 서버의 기본 제한 시간은 1.5초 | `TIMEOUT` |
| `unavailable` | 즉시 `503` | `UNAVAILABLE` |

리뷰 조회에 실패해도 상품·가격·재고가 정상이면 집계 API는 `200`과 `reviews: null`을 반환합니다.
