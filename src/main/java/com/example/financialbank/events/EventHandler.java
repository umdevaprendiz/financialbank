package com.example.financialbank.events;

// Um consumidor de eventos (projeção, alertas, notificações, e-mail...). O mesmo código
// roda com transporte local ou Kafka. Regras:
//  - name() é estável: vira o consumer group no Kafka e a chave de idempotência.
//  - handle() roda dentro de uma transação aberta pelo EventDispatcher, junto com a
//    marcação de "processado". Exceção desfaz as duas coisas e o evento volta a ser entregue.
//  - Pode receber evento de usuário que já foi excluído: precisa tolerar.
public interface EventHandler {

    String name();

    boolean supports(String eventType);

    void handle(DomainEvent event);
}
