---
paths:
  - "src/main/java/**/adapter/in/web/**"
---

Você está editando código de um adaptador web.

Controllers devem ser "leves" (thin) — delegue a execução imediatamente para serviços de aplicação.
NUNCA coloque lógica de negócio nos controllers.
Utilize DTOs (records), e não tipos de domínio, nas requisições HTTP.
Use @Valid em todos os corpos de requisição (request bodies).
Realize testes utilizando @WebMvcTest (focados em um único controller).
