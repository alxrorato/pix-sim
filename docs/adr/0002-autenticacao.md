# ADR 0002: Login próprio com JWT

- **Status:** aceito
- **Contexto:** a API precisa de autenticação com JWT. Opções: (a) provedor externo (Keycloak) como emissor;
  (b) endpoint de login próprio assinando JWT.
- **Decisão:** (b). Reduz a infraestrutura e mantém o foco no domínio financeiro. Criado o módulo `identidade`
  (cadastro, login, refresh), com os demais módulos atuando como resource server.
- **Consequências:**
    - O PixSim passa a **guardar credenciais**: exige hash forte de senha, proteção contra força bruta, política de senha
      e gestão da chave de assinatura (ver `security.md`).
    - Sem SSO, MFA ou recuperação de senha prontos (fora do escopo; MFA pode virar item futuro).
    - Testes de integração geram tokens pelo próprio fluxo de login ou por um helper de teste.
    - Como a validação de token usa o mecanismo padrão de resource server, migrar para um provedor externo no futuro
      exigiria mexer apenas no módulo `identidade` e na configuração do emissor.
- **Alternativa descartada:** Keycloak no compose. É a prática de mercado, mas aumenta o peso do ambiente e desvia do foco.
