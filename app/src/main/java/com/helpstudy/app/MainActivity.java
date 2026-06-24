package com.helpstudy.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final int BG = 0xFFF5F7F4;
    private static final int INK = 0xFF18211E;
    private static final int MUTED = 0xFF596763;
    private static final int PRIMARY = 0xFF2E7D6B;
    private static final int DANGER = 0xFFB23B3B;

    private StudyDb db;
    private Session session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = new StudyDb(this);
        session = new Session();
        showLogin();
    }

    private void showLogin() {
        LinearLayout box = page("HelpStudy", "Organize disciplinas, anotacoes e materiais de estudo.");
        final EditText email = input("E-mail", InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        final EditText password = input("Senha", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        box.addView(email);
        box.addView(password);
        box.addView(button("Entrar", PRIMARY, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                StudyDb.LoginResult result = db.login(text(email), text(password));
                if (!result.ok) {
                    toast(result.message);
                    return;
                }
                session.userId = result.user.id;
                session.userName = result.user.name;
                session.userEmail = result.user.email;
                session.userRole = result.user.role;
                showDashboard();
            }
        }));
        box.addView(button("Criar cadastro", 0xFF455A64, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showRegister();
            }
        }));
        box.addView(button("Confirmar e-mail", 0xFF6A6F2B, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showConfirmEmail("");
            }
        }));
        setContentView(wrap(box));
    }

    private void showRegister() {
        LinearLayout box = page("Cadastro", "O e-mail deve ser unico e confirmado antes do primeiro acesso.");
        final EditText name = input("Nome", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        final EditText email = input("E-mail", InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        final EditText password = input("Senha (minimo 6 caracteres)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        final CheckBox admin = new CheckBox(this);
        admin.setText("Cadastrar como administrador");
        admin.setTextColor(INK);
        final EditText adminCode = input("Codigo admin (ADMIN2026)", InputType.TYPE_CLASS_TEXT);
        adminCode.setVisibility(View.GONE);

        admin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                adminCode.setVisibility(admin.isChecked() ? View.VISIBLE : View.GONE);
            }
        });

        box.addView(name);
        box.addView(email);
        box.addView(password);
        box.addView(admin);
        box.addView(adminCode);
        box.addView(button("Cadastrar", PRIMARY, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                StudyDb.RegisterResult result = db.registerUser(text(name), text(email), text(password),
                        admin.isChecked(), text(adminCode));
                if (!result.ok) {
                    toast(result.message);
                    return;
                }
                showCopyableConfirmationCode(text(email), result.confirmationCode);
            }
        }));
        box.addView(button("Voltar ao login", 0xFF455A64, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showLogin();
            }
        }));
        setContentView(wrap(box));
    }

    private void showConfirmEmail(String suggestedEmail) {
        LinearLayout box = page("Confirmar e-mail", "Informe o codigo de seis digitos para liberar o login.");
        final EditText email = input("E-mail", InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        email.setText(suggestedEmail);
        final EditText code = input("Codigo", InputType.TYPE_CLASS_NUMBER);
        box.addView(email);
        box.addView(code);
        box.addView(button("Confirmar", PRIMARY, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (db.confirmEmail(text(email), text(code))) {
                    toast("E-mail confirmado. Voce ja pode entrar.");
                    showLogin();
                } else {
                    toast("Codigo ou e-mail invalido.");
                }
            }
        }));
        box.addView(button("Voltar", 0xFF455A64, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showLogin();
            }
        }));
        setContentView(wrap(box));
    }

    private void showCopyableConfirmationCode(final String email, final String code) {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(8), 0, dp(8), 0);

        TextView info = label("Prototipo sem servidor de e-mail. Copie ou anote este codigo para confirmar seu cadastro depois.", 14, INK);
        final EditText codeView = input("Codigo", InputType.TYPE_CLASS_NUMBER);
        codeView.setText(code);
        codeView.setSelectAllOnFocus(true);
        codeView.setFocusable(true);

        content.addView(info);
        content.addView(codeView);

        new AlertDialog.Builder(this)
                .setTitle("Codigo de confirmacao")
                .setView(content)
                .setPositiveButton("Confirmar agora", (dialog, which) -> showConfirmEmail(email))
                .setNeutralButton("Copiar codigo", (dialog, which) -> {
                    ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(ClipData.newPlainText("Codigo HelpStudy", code));
                        toast("Codigo copiado.");
                    }
                    showConfirmEmail(email);
                })
                .setNegativeButton("Depois", null)
                .show();
    }

    private void showDashboard() {
        LinearLayout box = page("Ola, " + session.userName, session.isAdmin() ? "Perfil administrador" : "Perfil estudante");
        box.addView(button(session.isAdmin() ? "Catalogo de disciplinas" : "Minha grade", PRIMARY, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showDisciplines();
            }
        }));
        box.addView(button("Anotacoes e materiais", PRIMARY, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showNotes();
            }
        }));
        box.addView(button("Conteudos compartilhados", 0xFF566E2B, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showSharedMaterials(false);
            }
        }));
        if (session.isAdmin()) {
            box.addView(button("Painel administrativo", 0xFF6A4B9B, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    showAdmin();
                }
            }));
        }
        box.addView(button("Sair", 0xFF455A64, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                session.clear();
                showLogin();
            }
        }));
        setContentView(wrap(box));
    }

    private void showDisciplines() {
        if (session.isAdmin()) {
            showAdminDisciplines();
        } else {
            showUserGrade();
        }
    }

    private void showAdminDisciplines() {
        LinearLayout box = page("Catalogo de disciplinas", "Somente administradores podem criar, editar ou remover disciplinas.");
        box.addView(button("Nova disciplina", PRIMARY, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showDisciplineForm(null);
            }
        }));

        List<Discipline> disciplines = db.listCatalogDisciplines();
        if (disciplines.isEmpty()) {
            box.addView(empty("Nenhuma disciplina cadastrada."));
        }
        for (final Discipline discipline : disciplines) {
            LinearLayout row = card();
            row.addView(label(discipline.title, 18, INK));
            if (discipline.description.length() > 0) {
                row.addView(label(discipline.description, 14, MUTED));
            }
            row.addView(button("Editar", 0xFF455A64, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    showDisciplineForm(discipline);
                }
            }));
            row.addView(button("Excluir", DANGER, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    confirmDisciplineDelete(discipline);
                }
            }));
            box.addView(row);
        }
        box.addView(backButton());
        setContentView(wrap(box));
    }

    private void showUserGrade() {
        LinearLayout box = page("Minha grade", "Adicione disciplinas do catalogo para organizar seus estudos.");
        box.addView(button("Adicionar disciplina a grade", PRIMARY, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showAddToGrade();
            }
        }));

        List<Discipline> disciplines = db.listUserDisciplines(session.userId);
        if (disciplines.isEmpty()) {
            box.addView(empty("Sua grade ainda esta vazia."));
        }
        for (final Discipline discipline : disciplines) {
            LinearLayout row = card();
            row.addView(label(discipline.title, 18, INK));
            if (discipline.description.length() > 0) {
                row.addView(label(discipline.description, 14, MUTED));
            }
            row.addView(button("Remover da grade", DANGER, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    confirmRemoveFromGrade(discipline);
                }
            }));
            box.addView(row);
        }
        box.addView(backButton());
        setContentView(wrap(box));
    }

    private void showAddToGrade() {
        LinearLayout box = page("Adicionar disciplina", "Escolha uma disciplina cadastrada pelo administrador.");
        List<Discipline> available = db.listAvailableDisciplines(session.userId);
        if (available.isEmpty()) {
            box.addView(empty("Nao ha novas disciplinas disponiveis."));
        }
        for (final Discipline discipline : available) {
            LinearLayout row = card();
            row.addView(label(discipline.title, 18, INK));
            if (discipline.description.length() > 0) {
                row.addView(label(discipline.description, 14, MUTED));
            }
            row.addView(button("Adicionar a minha grade", PRIMARY, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    db.addDisciplineToGrade(session.userId, discipline.id);
                    showUserGrade();
                }
            }));
            box.addView(row);
        }
        box.addView(button("Voltar", 0xFF455A64, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showUserGrade();
            }
        }));
        setContentView(wrap(box));
    }

    private void showDisciplineForm(final Discipline editing) {
        LinearLayout box = page(editing == null ? "Nova disciplina" : "Editar disciplina",
                "As anotacoes precisam estar vinculadas a uma disciplina.");
        final EditText title = input("Nome da disciplina", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        final EditText description = input("Descricao", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        if (editing != null) {
            title.setText(editing.title);
            description.setText(editing.description);
        }
        box.addView(title);
        box.addView(description);
        box.addView(button("Salvar", PRIMARY, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                boolean ok = editing == null
                        ? db.addCatalogDiscipline(session.userId, text(title), text(description)) != -1L
                        : db.updateCatalogDiscipline(editing.id, text(title), text(description));
                toast(ok ? "Disciplina salva." : "Informe o nome da disciplina.");
                if (ok) {
                    showDisciplines();
                }
            }
        }));
        box.addView(button("Cancelar", 0xFF455A64, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showDisciplines();
            }
        }));
        setContentView(wrap(box));
    }

    private void confirmDisciplineDelete(final Discipline discipline) {
        new AlertDialog.Builder(this)
                .setTitle("Excluir disciplina?")
                .setMessage("Esta disciplina sera removida do catalogo. Todas as grades, anotacoes e materiais vinculados a \"" + discipline.title + "\" tambem serao removidos permanentemente.")
                .setPositiveButton("Excluir", (dialog, which) -> {
                    db.deleteCatalogDiscipline(discipline.id);
                    showAdminDisciplines();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void confirmRemoveFromGrade(final Discipline discipline) {
        new AlertDialog.Builder(this)
                .setTitle("Remover da grade?")
                .setMessage("As suas anotacoes vinculadas a \"" + discipline.title + "\" serao removidas junto com a disciplina da sua grade.")
                .setPositiveButton("Remover", (dialog, which) -> {
                    db.removeDisciplineFromGrade(session.userId, discipline.id);
                    showUserGrade();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void showNotes() {
        LinearLayout box = page("Anotacoes", "Materiais novos ficam privados ate voce compartilhar.");
        box.addView(button("Nova anotacao", PRIMARY, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showNoteForm();
            }
        }));

        List<StudyNote> notes = db.listNotes(session.userId);
        if (notes.isEmpty()) {
            box.addView(empty("Nenhuma anotacao cadastrada."));
        }
        for (final StudyNote note : notes) {
            LinearLayout row = card();
            row.addView(label(note.title, 18, INK));
            row.addView(label(note.discipline + " | " + (note.shared ? "Compartilhado" : "Privado"), 13, MUTED));
            row.addView(label(note.body, 14, INK));
            row.addView(button(note.shared ? "Tornar privado" : "Compartilhar", 0xFF566E2B, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    db.setNoteShared(note.id, session.userId, !note.shared);
                    showNotes();
                }
            }));
            row.addView(button("Excluir", DANGER, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    db.deleteNote(note.id, session.userId);
                    showNotes();
                }
            }));
            box.addView(row);
        }
        box.addView(backButton());
        setContentView(wrap(box));
    }

    private void showNoteForm() {
        final List<Discipline> disciplines = db.listUserDisciplines(session.userId);
        if (disciplines.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("Adicione uma disciplina")
                    .setMessage("Uma anotacao so pode ser criada se estiver vinculada a uma disciplina da sua grade.")
                    .setPositiveButton("Adicionar a grade", (dialog, which) -> showAddToGrade())
                    .setNegativeButton("Cancelar", null)
                    .show();
            return;
        }

        LinearLayout box = page("Nova anotacao", "Registre resumos e conteudos dentro de uma disciplina.");
        final Spinner spinner = new Spinner(this);
        ArrayList<String> titles = new ArrayList<>();
        for (Discipline discipline : disciplines) {
            titles.add(discipline.title);
        }
        spinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, titles));
        final long[] selectedDisciplineId = {disciplines.get(0).id};
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedDisciplineId[0] = disciplines.get(position).id;
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        final EditText title = input("Titulo", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        final EditText body = input("Conteudo", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        body.setMinLines(5);
        box.addView(spinner);
        box.addView(title);
        box.addView(body);
        box.addView(button("Salvar privado", PRIMARY, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                long id = db.addNote(session.userId, selectedDisciplineId[0], text(title), text(body));
                toast(id == -1L ? "Preencha a anotacao corretamente." : "Anotacao salva como privada.");
                if (id != -1L) {
                    showNotes();
                }
            }
        }));
        box.addView(button("Cancelar", 0xFF455A64, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showNotes();
            }
        }));
        setContentView(wrap(box));
    }

    private void showSharedMaterials(boolean adminView) {
        LinearLayout box = page("Compartilhados", "Conteudos liberados explicitamente pelos usuarios.");
        List<StudyNote> notes = db.listSharedNotes();
        if (notes.isEmpty()) {
            box.addView(empty("Nenhum material compartilhado."));
        }
        for (StudyNote note : notes) {
            LinearLayout row = card();
            row.addView(label(note.title, 18, INK));
            row.addView(label(note.discipline + " | Autor: " + note.owner, 13, MUTED));
            row.addView(label(note.body, 14, INK));
            box.addView(row);
        }
        box.addView(adminView ? adminBackButton() : backButton());
        setContentView(wrap(box));
    }

    private void showAdmin() {
        LinearLayout box = page("Administracao", "Acompanhe usuarios e materiais compartilhados.");
        box.addView(button("Usuarios cadastrados", 0xFF6A4B9B, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showUsers();
            }
        }));
        box.addView(button("Materiais compartilhados", 0xFF566E2B, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showSharedMaterials(true);
            }
        }));
        box.addView(backButton());
        setContentView(wrap(box));
    }

    private void showUsers() {
        LinearLayout box = page("Usuarios", "Visao administrativa dos cadastros.");
        for (User user : db.listUsers()) {
            LinearLayout row = card();
            row.addView(label(user.name, 18, INK));
            row.addView(label(user.email, 14, MUTED));
            row.addView(label(user.role + " | " + (user.confirmed ? "Confirmado" : "Pendente"), 13, MUTED));
            box.addView(row);
        }
        box.addView(adminBackButton());
        setContentView(wrap(box));
    }

    private LinearLayout page(String title, String subtitle) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(24), dp(18), dp(24));
        box.setBackgroundColor(BG);
        box.addView(label(title, 26, INK));
        box.addView(label(subtitle, 14, MUTED));
        return box;
    }

    private ScrollView wrap(LinearLayout box) {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.addView(box);
        return scroll;
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, dp(12), 0, 0);
        card.setLayoutParams(params);
        card.setBackgroundColor(0xFFFFFFFF);
        return card;
    }

    private TextView label(String text, int size, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(0, dp(5), 0, dp(5));
        view.setLineSpacing(0f, 1.12f);
        return view;
    }

    private TextView empty(String text) {
        TextView view = label(text, 15, MUTED);
        view.setGravity(Gravity.CENTER);
        view.setPadding(0, dp(24), 0, dp(24));
        return view;
    }

    private EditText input(String hint, int type) {
        EditText editText = new EditText(this);
        editText.setHint(hint);
        editText.setSingleLine((type & InputType.TYPE_TEXT_FLAG_MULTI_LINE) == 0);
        editText.setInputType(type);
        editText.setTextColor(INK);
        editText.setHintTextColor(0xFF7B8783);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, dp(10), 0, 0);
        editText.setLayoutParams(params);
        return editText;
    }

    private Button button(String text, int color, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(0xFFFFFFFF);
        button.setBackgroundColor(color);
        button.setAllCaps(false);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        params.setMargins(0, dp(12), 0, 0);
        button.setLayoutParams(params);
        return button;
    }

    private Button backButton() {
        return button("Voltar", 0xFF455A64, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showDashboard();
            }
        });
    }

    private Button adminBackButton() {
        return button("Voltar", 0xFF455A64, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showAdmin();
            }
        });
    }

    private String text(EditText editText) {
        return editText.getText().toString().trim();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
