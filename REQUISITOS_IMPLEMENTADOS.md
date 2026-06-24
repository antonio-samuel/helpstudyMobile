# Requisitos implementados no HelpStudy

## Requisitos funcionais

- RF01 Cadastro de Usuario: tela de cadastro com nome, e-mail, senha e perfil.
- RF02 Login de Usuario: autenticacao por e-mail e senha apos confirmacao.
- RF03 Cadastro de Disciplinas: criacao, edicao e exclusao de disciplinas restritas ao administrador.
- RF04 Adicao de Anotacoes: criacao de anotacao vinculada a disciplina.
- RF05 Compartilhamento de Materiais: botao para tornar anotacao compartilhada ou privada.
- RF06 Visualizacao de Conteudos: listagem de anotacoes proprias e materiais compartilhados.

## Requisitos nao funcionais

- RNF01 Usabilidade: telas simples, diretas e com navegacao por botoes.
- RNF02 Desempenho: persistencia local SQLite, adequada para respostas rapidas.
- RNF03 Seguranca: autenticacao obrigatoria e senha protegida com PBKDF2 + sal.
- RNF04 Compatibilidade: `minSdk 23`, iniciando suporte em Android Marshmallow 6.0.
- RNF05 Disponibilidade: dados locais acessiveis sem servidor externo.

## Regras de negocio

- RN001 Unicidade de cadastro: e-mail com restricao `UNIQUE` no SQLite e validacao antes de inserir.
- RN002 Restricao de exclusao de disciplina: alerta antes de remover disciplina, grades e anotacoes vinculadas.
- RN003 Acesso ao app: criacao e compartilhamento exigem login confirmado.
- RN004 Privacidade do material: anotacoes nascem privadas e so ficam publicas por acao de compartilhar.
- RN005 Inserir anotacoes: o app bloqueia criacao de anotacao quando nao ha disciplina cadastrada.

## Perfis

- Usuario normal: visualiza o catalogo, adiciona disciplinas a propria grade, cria anotacoes e compartilha materiais proprios.
- Administrador: gerencia o catalogo de disciplinas e acessa painel com usuarios cadastrados e materiais compartilhados.

## Dados

- Banco local: SQLite via `SQLiteOpenHelper`.
- Tabelas: `users`, `disciplines`, `user_disciplines`, `notes`.
- Relacionamentos: disciplinas do catalogo criadas por admin; grade por usuario; anotacoes vinculadas a disciplina e usuario.
