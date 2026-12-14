# MOIRÉ 의류 스토어

저장소 루트에서 Spring Boot 서버와 프런트엔드 개발 서버를 각각 실행합니다.

```sh
cd back/ecommerce
./gradlew bootRun
```

```sh
cd front
npm ci
npm run dev
```

Vite는 `/api` 요청을 기본적으로 `http://localhost:8080`에 전달합니다. 주소가 다르면 `.env.example`을 참고해 `front/.env.local`에서 `API_PROXY_TARGET`을 설정하세요. 운영 환경에서는 프런트엔드 정적 파일을 제공하는 서버가 같은 출처의 `/api`를 Spring Boot 서버로 전달해야 합니다.

현재 API는 상품과 상점 조회에도 로그인을 요구합니다. 상품을 보려면 DB에 활성 상점과 판매 중인 상품이 있어야 하며, 주문에는 재고가 있는 사이즈가 필요합니다. 장바구니는 브라우저 메모리에 유지되며 한 번에 한 상점의 상품을 담을 수 있습니다. 상품 API의 데이터에 이미지 URL이 없어 목록에는 상품 코드가 표시됩니다.

`npm run lint`로 코드 검사를, `npm run build`로 배포 빌드를 실행합니다.
