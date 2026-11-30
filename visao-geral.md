# SnackSys — Visão Geral do Projeto

## 1. Apresentação

O **SnackSys (Snack System)** é um projeto acadêmico da disciplina de **Garantia da Qualidade de Software**, cujo objetivo é desenvolver um sistema completo de gestão para uma pequena lanchonete de proposta gourmet, especializada na venda presencial de salgados, doces, cafés, bebidas e outros produtos.

O projeto abrangerá todo o ciclo de desenvolvimento de software, incluindo levantamento e definição de requisitos, regras de negócio, modelagem do banco de dados, desenvolvimento do back-end e front-end, testes, documentação e garantia da qualidade do sistema.

## 2. Objetivo do sistema

Desenvolver uma aplicação funcional, organizada, confiável e fácil de utilizar para administrar as principais operações da lanchonete, priorizando o atendimento presencial por meio de um **totem de autoatendimento**, semelhante aos utilizados por grandes redes de fast-food.

O cliente deverá poder consultar o cardápio digital no totem, visualizar produtos e preços, selecionar os itens desejados, definir suas quantidades e montar o pedido. Após confirmar o pedido, o sistema deverá registrá-lo e disponibilizar as informações necessárias para que a equipe da lanchonete possa prepará-lo e acompanhar seu andamento até a retirada pelo cliente.

O estabelecimento não terá foco em delivery. O objetivo é otimizar e organizar a experiência presencial, desde a seleção dos produtos no totem até a preparação e a entrega do pedido.

O uso de pagers físicos não faz parte do escopo inicial. Caso seja viável e haja tempo, uma integração ou protótipo de pager com Arduino poderá ser avaliada posteriormente como melhoria opcional, sem comprometer a entrega das funcionalidades essenciais.

## 3. Principais funcionalidades previstas

### 3.1. Totem de autoatendimento

- Exibição do cardápio com categorias, produtos, descrições, preços e disponibilidade.
- Navegação entre categorias e consulta dos detalhes dos produtos.
- Seleção de produtos, ajuste de quantidades e montagem do carrinho.
- Visualização e revisão dos itens e do valor total antes da confirmação.
- Confirmação e registro do pedido.
- Apresentação de uma identificação do pedido e das instruções para acompanhar sua preparação e realizar a retirada.
- Tratamento claro de situações como produto indisponível, carrinho vazio e falha durante a confirmação.

As regras definitivas de pagamento, identificação do pedido e comunicação do status ao cliente deverão ser definidas durante o levantamento de requisitos. Não se deve presumir que o totem estará integrado a um terminal de pagamento físico antes de avaliar as opções disponíveis.

### 3.2. Gestão de funcionários e usuários

- Cadastro, consulta, edição e desativação de funcionários e usuários.
- Organização dos perfis de acesso de acordo com as responsabilidades de cada função.
- Controle das permissões para acessar e executar operações administrativas e operacionais.
- Proteção das áreas internas do sistema contra acessos não autorizados.

### 3.3. Gestão de produtos e categorias

- Cadastro, consulta, edição e desativação de produtos.
- Organização dos produtos por categorias, como salgados, doces, cafés e bebidas.
- Definição de preços, descrições e outras informações relevantes.
- Controle da disponibilidade dos produtos exibidos no totem.
- Possibilidade de impedir novos pedidos de produtos indisponíveis, de acordo com as regras definidas.

### 3.4. Controle de estoque

- Registro e acompanhamento das quantidades em estoque.
- Registro de entradas, saídas e ajustes de estoque.
- Identificação de produtos com estoque baixo ou indisponíveis.
- Definição de como os pedidos confirmados e os cancelamentos afetarão o estoque.
- Histórico de movimentações para facilitar a conferência e a identificação de inconsistências.

A equipe deverá definir o nível de controle adequado ao escopo: por exemplo, controlar unidades de produtos vendidos diretamente ou, se houver necessidade e tempo, controlar ingredientes e fichas técnicas. O controle por ingredientes não deve ser presumido como requisito obrigatório antes dessa decisão.

### 3.5. Gestão e acompanhamento de pedidos

- Registro dos pedidos realizados pelo totem.
- Armazenamento dos itens, quantidades, preços aplicados e valor total do pedido.
- Identificação única do pedido para evitar confusões durante a operação.
- Acompanhamento de estados operacionais, como recebido, em preparo, pronto para retirada e finalizado, conforme as regras aprovadas.
- Disponibilização dos pedidos para que a equipe responsável possa visualizar e atualizar seu andamento.
- Tratamento de cancelamentos, falhas e outras situações excepcionais de acordo com regras de negócio explícitas.
- Consulta ao histórico de pedidos, conforme as permissões dos usuários.

### 3.6. Pagamentos

- Registro da forma de pagamento e da situação do pagamento, conforme o fluxo escolhido.
- Associação das informações financeiras ao pedido correspondente.
- Tratamento de pagamentos pendentes, recusados, cancelados ou confirmados, caso essas situações sejam aplicáveis à solução escolhida.
- Preservação da consistência entre o status do pedido e o status do pagamento.

A forma de pagamento — por exemplo, pagamento no próprio totem, em um caixa separado ou por outro procedimento — ainda deverá ser definida pela equipe após avaliar custos, viabilidade técnica e requisitos acadêmicos. O sistema não deverá armazenar dados sensíveis de cartões sem uma necessidade justificada e uma solução apropriada.

### 3.7. Acompanhamento operacional

- Visualização centralizada dos pedidos recebidos.
- Organização dos pedidos por situação e, quando útil, por horário ou prioridade.
- Atualização do estado do pedido pela equipe responsável.
- Identificação clara dos pedidos que estão em preparo, prontos para retirada ou finalizados.
- Disponibilização das informações necessárias para a equipe entregar o pedido correto ao cliente.

A forma de exibir ao cliente que um pedido está pronto — por exemplo, em uma tela de chamada ou pela consulta de seu número — será definida no planejamento. Um pager físico ou um protótipo com Arduino poderá ser considerado futuramente, mas não é uma dependência do MVP.

### 3.8. Relatórios e consultas gerenciais

- Consulta de pedidos e vendas por períodos.
- Identificação de produtos mais vendidos.
- Consulta de informações sobre estoque e produtos com baixo saldo.
- Disponibilização de informações que ajudem a acompanhar a operação da lanchonete.

Os relatórios prioritários deverão ser definidos com base nas necessidades do negócio e no tempo disponível para o projeto.

## 4. Escopo e limites iniciais

O SnackSys terá como prioridade o **atendimento presencial por totem de autoatendimento** e a gestão interna necessária para processar os pedidos.

O foco da primeira versão será oferecer um fluxo completo e consistente: o cliente consulta o cardápio, monta e confirma um pedido no totem; o pedido é registrado; a equipe o visualiza e prepara; seu estado é atualizado; e a retirada é finalizada conforme o procedimento definido.

Funcionalidades como delivery, aplicativo próprio para celular, integração com plataformas externas de entrega, programa de fidelidade, múltiplas unidades, integração real com terminais de pagamento e pager físico não devem ser tratadas como requisitos iniciais sem aprovação explícita da equipe. Algumas poderão ser avaliadas como extensões futuras se houver tempo, necessidade e viabilidade.

## 5. Abordagem de desenvolvimento

O SnackSys será desenvolvido em equipe, com divisão de responsabilidades e decisões técnicas tomadas de forma colaborativa. A escolha das tecnologias, da linguagem de programação, do banco de dados, da arquitetura e das ferramentas deverá considerar os objetivos acadêmicos, os requisitos do sistema, as competências da equipe, o prazo e as oportunidades de aprendizado.

O desenvolvimento deverá ocorrer de forma incremental. Antes da implementação, a equipe deverá entender os requisitos e validar as regras de negócio; em seguida, poderá modelar os dados, definir a arquitetura, preparar o ambiente, implementar as funcionalidades por etapas e testar cada entrega.

Como o projeto pertence à disciplina de Garantia da Qualidade de Software, a qualidade deverá ser considerada durante todo o ciclo, e não apenas na fase final. Isso inclui requisitos verificáveis, critérios de aceitação, rastreabilidade, testes, revisão de código, tratamento de erros, segurança, integridade dos dados e documentação útil.

## 6. Objetivos de qualidade

O sistema deverá buscar:

- **Correção funcional:** comportar-se de acordo com os requisitos e as regras de negócio aprovados.
- **Consistência dos dados:** preservar a integridade de pedidos, itens, preços, estoque e pagamentos.
- **Usabilidade:** oferecer uma experiência simples para clientes que utilizam o totem e para funcionários que operam o sistema.
- **Segurança:** controlar permissões, proteger credenciais e reduzir acessos indevidos.
- **Confiabilidade:** tratar erros de forma previsível e evitar pedidos duplicados ou dados inconsistentes.
- **Manutenibilidade:** manter código organizado, legível, modular e documentado na medida necessária.
- **Testabilidade:** permitir validar requisitos e detectar defeitos por meio de testes apropriados.
- **Rastreabilidade:** relacionar requisitos, decisões, implementação e testes relevantes.

## 7. Situação das decisões

Atualizado em 29/11/2026. O registro oficial está em [decisoes.md](decisoes.md) e prevalece sobre os trechos deste documento que ainda tratam estes temas como futuros.

### 7.1 Já definidas

- Linguagem, frameworks e banco: Java 21, Spring Boot, Thymeleaf e PostgreSQL 17.
- Versionamento do esquema: migrations com Flyway.
- Pagamento: simulado, no totem.
- Controle de estoque: por unidade de produto.
- Perfis de funcionários: Gerente e Atendente.
- Cancelamento: permitido somente antes do preparo, por atendente ou gerente, com motivo e reembolso simulado.
- Baixa de estoque: no pagamento aprovado.
- Chamada do cliente: pelo nome e pelo número do dia.
- Permissões de cada perfil: matriz em `regras-de-negocio.md`, seção 5.
- Aviso de pedido pronto: existe uma tela de chamada.

### 7.2 Ainda pendentes

- Arquitetura e organização dos módulos.
- Equipamento e modo de operação do totem: computador, monitor touchscreen ou outra alternativa viável.
- Indisponibilidade de produtos durante a compra.
- Tempos do Pix e do retorno ao início do totem.
- Estratégia de testes, integração, implantação e apresentação acadêmica.
- Viabilidade de um pager físico com Arduino como extensão opcional futura.

As decisões tomadas pelo grupo estão em [decisoes.md](decisoes.md).

## 8. Orientação para o planejamento

Antes de iniciar a programação, a equipe deverá definir e validar o escopo, identificar atores e processos, detalhar os requisitos e as regras de negócio, avaliar as tecnologias e os riscos e estabelecer critérios de aceitação.

O planejamento deverá distinguir claramente requisitos essenciais, funcionalidades importantes e melhorias opcionais. A prioridade será um MVP que demonstre de ponta a ponta o fluxo de autoatendimento e processamento de pedidos, mantendo a integridade dos dados e uma cobertura de testes adequada.

O resultado esperado é um sistema de gestão de lanchonete bem estruturado, funcional, testável e documentado, acompanhado de uma equipe que compreenda o que desenvolveu e consiga justificar as decisões tomadas durante o projeto.
