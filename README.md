# HelpStudy Android

Aplicativo mobile baseado na documentacao do projeto OEC/HelpStudy.

## Escopo implementado

- Cadastro com nome, e-mail, senha e tipo de usuario.
- Unicidade de e-mail no banco SQLite.
- Confirmacao de e-mail por codigo gerado localmente para prototipo academico.
- Login apenas para usuarios confirmados.
- Senhas criptografadas com PBKDF2, sal aleatorio e comparacao segura.
- Perfis de usuario: normal e administrador.
- Somente administrador cria, edita e exclui disciplinas do catalogo.
- Usuario normal visualiza disciplinas disponiveis e adiciona materias a propria grade.
- Alerta de exclusao de disciplina informando remocao de grades, anotacoes e materiais vinculados.
- Cadastro de anotacoes sempre vinculado a uma disciplina.
- Materiais privados por padrao, com acao explicita para compartilhar.
- Area administrativa com listagem de usuarios e conteudos compartilhados.
- Dados iniciais para demonstracao: usuarios, disciplinas, grades e materiais compartilhados.
- Compatibilidade inicial: Android Marshmallow 6.0 ou superior (`minSdk 23`).

## Como abrir

Abra esta pasta no Android Studio:

`outputs/HelpStudyApp`

Depois sincronize o Gradle e execute em um emulador ou aparelho Android 6.0+.

## Observacao sobre confirmacao de e-mail

Como este projeto nao depende de servidor externo, o envio de e-mail foi simulado exibindo o codigo de confirmacao na tela. O codigo aparece em um campo copiavel e tambem pode ser colado na tela de confirmacao. Em producao, a classe `StudyDb` pode ser integrada a uma API de e-mail.

## Dados de exemplo

Contas ja confirmadas:

- Administrador: `admin@helpstudy.com` / `123456`
- Usuario: `maria@helpstudy.com` / `123456`
- Usuario: `joao@helpstudy.com` / `123456`
- Usuario: `ana@helpstudy.com` / `123456`

O banco inicial tambem inclui disciplinas como Matematica, Portugues, Historia, Programacao Mobile, Banco de Dados e Ingles Instrumental, alem de grades e materiais compartilhados.
"# helpstudyMobile" 
