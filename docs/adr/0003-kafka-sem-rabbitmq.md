# ADR 0003: Kafka como única plataforma de mensageria

- **Status:** aceito
- **Contexto:** a lista de tecnologias cita Kafka ou RabbitMQ.
- **Decisão:** apenas Kafka. Eventos de domínio se beneficiam de log persistente, reprocessamento e ordenação por chave (conta).
- **Consequências:** consumidores precisam ser idempotentes (entrega at-least-once). Se surgir caso de fila de tarefas pontuais
  que justifique RabbitMQ, abrir novo ADR; não adicionar por completude de portfólio.
