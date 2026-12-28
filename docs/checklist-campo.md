# Checklist do teste de campo (APK de debug)

Teste no celular, na rua. Marque cada item. Se algo der errado, anote **o número do item**, o modelo do celular, a versão do Android e, se puder, tire um print.

## Antes de sair

- [ ] Baixe o APK no GitHub: **Actions → Build Android → o run mais recente da `main` → Artifacts → `apk-campo-debug-sem-chave`**. É preciso estar logado no GitHub.
- [ ] Já tem uma versão instalada? **Desinstale antes.** Cada APK do GitHub sai com uma assinatura diferente, e o Android recusa instalar por cima. Desinstalar apaga os testes anteriores.
- [ ] Instale (permita "instalar apps desconhecidos" quando o Android pedir) e abra o app.
- [ ] Permita a **localização** quando o app pedir.
- [ ] Em **Configurações → Modo de teste (só no debug)**, toque em **Carregar rota de exemplo** ou em **Criar parada onde estou**. Para testar a chegada, crie 2 ou 3 paradas em lugares perto de você.

## Sem chave do Google

- [ ] 1. Abra **Meu dia → Rota de teste**. Aparece a lista de paradas, sem nenhum aviso sobre chave ou Google.
- [ ] 2. As paradas seguem a ordem da rota, e as distâncias aparecem "em linha reta".
- [ ] 3. Não há botão para abrir o Google Maps: a rota é feita só pelo app.

## Chegada e check-in

- [ ] 4. Ao chegar perto de uma parada aparece "Você chegou", e o check-in **não** abre sozinho.
- [ ] 5. Faça o check-in longe do cliente (mais de 150 m): o app avisa "Distante", mas deixa fazer.
- [ ] 6. Com um check-in aberto, feche o app pelo multitarefa (ou reinicie o celular), abra de novo e entre em **Meu dia → Rota de teste**: a ficha volta com o cronômetro contando desde o check-in.

## Atendimento

- [ ] 7. Com texto curto, o botão de check-out fica **cinza** e mostra o que falta (ex.: "Faltam 3 caracteres").
- [ ] 8. Com o texto válido (15 letras ou números e 3 palavras), o botão fica **verde**.
- [ ] 9. O ditado pelo microfone funciona em português.
- [ ] 10. Tire 3 fotos: a 4ª não é aceita. Remover uma foto antes do check-out funciona.
- [ ] 11. Digite, feche a ficha e abra de novo: o texto continua lá. Gire o celular: o texto continua.
- [ ] 12. Toque duas vezes rápido no check-out: fica só **um** atendimento.
- [ ] 13. Depois do check-out o app oferece a próxima parada.

## Ausência, pular e pausar

- [ ] 14. **Cliente ausente / não atendido** sem motivo: o app não deixa salvar. "Outro" exige texto.
- [ ] 15. **Pular** (no lugar de "Próxima" enquanto a parada não tem atendimento) pede o motivo.
- [ ] 16. Volte numa parada pulada pela gaveta **Pendências**: o check-in funciona e a visita entra na fila.
- [ ] 17. Volte num cliente marcado como **ausente** (aparece como "Retorno necessário"): **Novo check-in** abre uma nova tentativa, sem as fotos da ausência. No check-out, a fila fica com dois envios, a ausência e a visita.
- [ ] 18. Durante um check-in, não dá para pausar a rota.
- [ ] 19. **Pausar rota** (na gaveta Pendências) tira a navegação da tela; **Retomar rota** volta para a navegação.

## Fila de envio (sem internet)

- [ ] 20. Com o celular em **modo avião**, faça um atendimento: a gaveta **Pendências** mostra "Pendente de envio".
- [ ] 21. Desligue o modo avião: em alguns segundos aparece "Enviado". Sem servidor em Configurações, o envio é simulado e nada sai do celular.
- [ ] 22. Em **Modo de teste**, ligue **Simular falha no envio** e faça um atendimento: aparece "Falha no envio, vai tentar de novo". Desligue a falha e toque em **Enviar agora**: vira "Enviado".

## Para saber

- O APK de teste não tem chave do Google: navegação guiada e cálculo de rota pelas ruas ficam desligados de propósito.
- Sem servidor em Configurações → Envio das visitas, nada é enviado. Para ligar, ver `backend/README.md`.
- Voltar a um cliente **ausente** é permitido. A ausência continua registrada, e a nova visita entra na fila como outro envio.
