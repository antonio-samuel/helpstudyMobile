package com.helpstudy.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.text.TextUtils;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class StudyDb extends SQLiteOpenHelper {
    private static final String DB_NAME = "helpstudy.db";
    private static final int DB_VERSION = 2;
    private static final String ROLE_USER = "USER";
    private static final String ROLE_ADMIN = "ADMIN";

    StudyDb(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "email TEXT NOT NULL UNIQUE," +
                "password_hash TEXT NOT NULL," +
                "password_salt TEXT NOT NULL," +
                "role TEXT NOT NULL DEFAULT 'USER'," +
                "confirmed INTEGER NOT NULL DEFAULT 0," +
                "confirmation_code TEXT NOT NULL," +
                "created_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE disciplines (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "created_by INTEGER NOT NULL," +
                "title TEXT NOT NULL UNIQUE," +
                "description TEXT," +
                "created_at INTEGER NOT NULL," +
                "FOREIGN KEY(created_by) REFERENCES users(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE user_disciplines (" +
                "user_id INTEGER NOT NULL," +
                "discipline_id INTEGER NOT NULL," +
                "created_at INTEGER NOT NULL," +
                "PRIMARY KEY(user_id, discipline_id)," +
                "FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE," +
                "FOREIGN KEY(discipline_id) REFERENCES disciplines(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE notes (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "discipline_id INTEGER NOT NULL," +
                "user_id INTEGER NOT NULL," +
                "title TEXT NOT NULL," +
                "body TEXT NOT NULL," +
                "shared INTEGER NOT NULL DEFAULT 0," +
                "created_at INTEGER NOT NULL," +
                "FOREIGN KEY(discipline_id) REFERENCES disciplines(id) ON DELETE CASCADE," +
                "FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE)");

        seedData(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS notes");
        db.execSQL("DROP TABLE IF EXISTS user_disciplines");
        db.execSQL("DROP TABLE IF EXISTS disciplines");
        db.execSQL("DROP TABLE IF EXISTS users");
        onCreate(db);
    }

    RegisterResult registerUser(String name, String email, String password, boolean admin, String adminCode) {
        String normalizedEmail = normalizeEmail(email);
        if (isBlank(name) || isBlank(normalizedEmail) || isBlank(password)) {
            return RegisterResult.error("Preencha nome, e-mail e senha.");
        }
        if (!normalizedEmail.contains("@") || !normalizedEmail.contains(".")) {
            return RegisterResult.error("Informe um e-mail valido.");
        }
        if (password.length() < 6) {
            return RegisterResult.error("A senha precisa ter pelo menos 6 caracteres.");
        }
        if (findUserByEmail(normalizedEmail) != null) {
            return RegisterResult.error("Este e-mail ja esta cadastrado.");
        }
        if (admin && !"ADMIN2026".equals(adminCode)) {
            return RegisterResult.error("Codigo de administrador invalido.");
        }

        PasswordHasher.PasswordRecord record = PasswordHasher.hash(password);
        String code = generateConfirmationCode();
        ContentValues values = new ContentValues();
        values.put("name", name.trim());
        values.put("email", normalizedEmail);
        values.put("password_hash", record.hash);
        values.put("password_salt", record.salt);
        values.put("role", admin ? ROLE_ADMIN : ROLE_USER);
        values.put("confirmed", 0);
        values.put("confirmation_code", code);
        values.put("created_at", System.currentTimeMillis());

        long id = getWritableDatabase().insert("users", null, values);
        if (id == -1L) {
            return RegisterResult.error("Nao foi possivel concluir o cadastro.");
        }
        return RegisterResult.success(code);
    }

    boolean confirmEmail(String email, String code) {
        String normalizedEmail = normalizeEmail(email);
        ContentValues values = new ContentValues();
        values.put("confirmed", 1);
        return getWritableDatabase().update("users", values,
                "email = ? AND confirmation_code = ?",
                new String[]{normalizedEmail, code == null ? "" : code.trim()}) > 0;
    }

    LoginResult login(String email, String password) {
        UserCredentials credentials = findCredentialsByEmail(normalizeEmail(email));
        if (credentials == null) {
            return LoginResult.error("E-mail ou senha invalidos.");
        }
        if (!credentials.confirmed) {
            return LoginResult.error("Confirme o e-mail antes de acessar o aplicativo.");
        }
        if (!PasswordHasher.verify(password, credentials.salt, credentials.hash)) {
            return LoginResult.error("E-mail ou senha invalidos.");
        }
        return LoginResult.success(new User(credentials.id, credentials.name, credentials.email,
                credentials.role, credentials.confirmed));
    }

    long addCatalogDiscipline(long adminId, String title, String description) {
        if (isBlank(title)) {
            return -1L;
        }
        ContentValues values = new ContentValues();
        values.put("created_by", adminId);
        values.put("title", title.trim());
        values.put("description", description == null ? "" : description.trim());
        values.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insert("disciplines", null, values);
    }

    boolean updateCatalogDiscipline(long disciplineId, String title, String description) {
        if (isBlank(title)) {
            return false;
        }
        ContentValues values = new ContentValues();
        values.put("title", title.trim());
        values.put("description", description == null ? "" : description.trim());
        return getWritableDatabase().update("disciplines", values,
                "id = ?", new String[]{String.valueOf(disciplineId)}) > 0;
    }

    boolean deleteCatalogDiscipline(long disciplineId) {
        return getWritableDatabase().delete("disciplines", "id = ?",
                new String[]{String.valueOf(disciplineId)}) > 0;
    }

    boolean addDisciplineToGrade(long userId, long disciplineId) {
        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("discipline_id", disciplineId);
        values.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insertWithOnConflict("user_disciplines", null, values,
                SQLiteDatabase.CONFLICT_IGNORE) != -1L;
    }

    boolean removeDisciplineFromGrade(long userId, long disciplineId) {
        SQLiteDatabase writable = getWritableDatabase();
        writable.delete("notes", "user_id = ? AND discipline_id = ?", args(userId, disciplineId));
        return writable.delete("user_disciplines", "user_id = ? AND discipline_id = ?",
                args(userId, disciplineId)) > 0;
    }

    List<Discipline> listCatalogDisciplines() {
        return queryDisciplines("1 = 1", null);
    }

    List<Discipline> listUserDisciplines(long userId) {
        String sql = "SELECT d.id, d.title, d.description FROM disciplines d " +
                "INNER JOIN user_disciplines ud ON ud.discipline_id = d.id " +
                "WHERE ud.user_id = ? ORDER BY d.title ASC";
        return rawDisciplines(sql, new String[]{String.valueOf(userId)});
    }

    List<Discipline> listAvailableDisciplines(long userId) {
        String sql = "SELECT d.id, d.title, d.description FROM disciplines d " +
                "WHERE d.id NOT IN (SELECT discipline_id FROM user_disciplines WHERE user_id = ?) " +
                "ORDER BY d.title ASC";
        return rawDisciplines(sql, new String[]{String.valueOf(userId)});
    }

    long addNote(long userId, long disciplineId, String title, String body) {
        if (disciplineId <= 0L || isBlank(title) || isBlank(body)) {
            return -1L;
        }
        if (!disciplineBelongsToUser(disciplineId, userId)) {
            return -1L;
        }
        ContentValues values = new ContentValues();
        values.put("discipline_id", disciplineId);
        values.put("user_id", userId);
        values.put("title", title.trim());
        values.put("body", body.trim());
        values.put("shared", 0);
        values.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insert("notes", null, values);
    }

    boolean setNoteShared(long noteId, long userId, boolean shared) {
        ContentValues values = new ContentValues();
        values.put("shared", shared ? 1 : 0);
        return getWritableDatabase().update("notes", values,
                "id = ? AND user_id = ?", args(noteId, userId)) > 0;
    }

    boolean deleteNote(long noteId, long userId) {
        return getWritableDatabase().delete("notes", "id = ? AND user_id = ?",
                args(noteId, userId)) > 0;
    }

    List<StudyNote> listNotes(long userId) {
        return queryNotes("n.user_id = ?", new String[]{String.valueOf(userId)}, "d.title ASC, n.title ASC");
    }

    List<StudyNote> listSharedNotes() {
        return queryNotes("n.shared = 1", null, "n.created_at DESC");
    }

    List<User> listUsers() {
        ArrayList<User> rows = new ArrayList<>();
        Cursor cursor = getReadableDatabase().query("users",
                new String[]{"id", "name", "email", "role", "confirmed"},
                null, null, null, null, "name ASC");
        try {
            while (cursor.moveToNext()) {
                rows.add(new User(cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                        cursor.getString(3), cursor.getInt(4) == 1));
            }
        } finally {
            cursor.close();
        }
        return rows;
    }

    private List<Discipline> queryDisciplines(String selection, String[] args) {
        Cursor cursor = getReadableDatabase().query("disciplines",
                new String[]{"id", "title", "description"}, selection, args, null, null, "title ASC");
        try {
            return readDisciplines(cursor);
        } finally {
            cursor.close();
        }
    }

    private List<Discipline> rawDisciplines(String sql, String[] args) {
        Cursor cursor = getReadableDatabase().rawQuery(sql, args);
        try {
            return readDisciplines(cursor);
        } finally {
            cursor.close();
        }
    }

    private List<Discipline> readDisciplines(Cursor cursor) {
        ArrayList<Discipline> rows = new ArrayList<>();
        while (cursor.moveToNext()) {
            rows.add(new Discipline(cursor.getLong(0), cursor.getString(1), cursor.getString(2)));
        }
        return rows;
    }

    private List<StudyNote> queryNotes(String selection, String[] args, String orderBy) {
        ArrayList<StudyNote> rows = new ArrayList<>();
        String sql = "SELECT n.id, d.title, n.title, n.body, n.shared, u.name " +
                "FROM notes n " +
                "INNER JOIN disciplines d ON d.id = n.discipline_id " +
                "INNER JOIN users u ON u.id = n.user_id " +
                "WHERE " + selection + " ORDER BY " + orderBy;
        Cursor cursor = getReadableDatabase().rawQuery(sql, args);
        try {
            while (cursor.moveToNext()) {
                rows.add(new StudyNote(cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                        cursor.getString(3), cursor.getInt(4) == 1, cursor.getString(5)));
            }
        } finally {
            cursor.close();
        }
        return rows;
    }

    private boolean disciplineBelongsToUser(long disciplineId, long userId) {
        Cursor cursor = getReadableDatabase().query("user_disciplines", new String[]{"discipline_id"},
                "discipline_id = ? AND user_id = ?", args(disciplineId, userId), null, null, null);
        try {
            return cursor.moveToFirst();
        } finally {
            cursor.close();
        }
    }

    private User findUserByEmail(String email) {
        UserCredentials credentials = findCredentialsByEmail(email);
        if (credentials == null) {
            return null;
        }
        return new User(credentials.id, credentials.name, credentials.email, credentials.role, credentials.confirmed);
    }

    private UserCredentials findCredentialsByEmail(String email) {
        if (isBlank(email)) {
            return null;
        }
        Cursor cursor = getReadableDatabase().query("users",
                new String[]{"id", "name", "email", "password_hash", "password_salt", "role", "confirmed"},
                "email = ?", new String[]{email}, null, null, null);
        try {
            if (!cursor.moveToFirst()) {
                return null;
            }
            return new UserCredentials(cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                    cursor.getString(3), cursor.getString(4), cursor.getString(5), cursor.getInt(6) == 1);
        } finally {
            cursor.close();
        }
    }

    private void seedData(SQLiteDatabase db) {
        long admin = insertSeedUser(db, "Administrador HelpStudy", "admin@helpstudy.com", "123456", ROLE_ADMIN, "111111");
        long maria = insertSeedUser(db, "Maria Oliveira", "maria@helpstudy.com", "123456", ROLE_USER, "222222");
        long joao = insertSeedUser(db, "Joao Santos", "joao@helpstudy.com", "123456", ROLE_USER, "333333");
        insertSeedUser(db, "Ana Costa", "ana@helpstudy.com", "123456", ROLE_USER, "444444");

        long math = insertSeedDiscipline(db, admin, "Matematica", "Funcoes, equacoes, porcentagem e raciocinio logico.");
        long portuguese = insertSeedDiscipline(db, admin, "Portugues", "Interpretacao de texto, redacao e gramatica.");
        long history = insertSeedDiscipline(db, admin, "Historia", "Brasil Republica, cidadania e movimentos sociais.");
        long mobile = insertSeedDiscipline(db, admin, "Programacao Mobile", "Android, ciclo de vida, interfaces e persistencia local.");
        long database = insertSeedDiscipline(db, admin, "Banco de Dados", "Modelagem, SQL, SQLite e integridade referencial.");
        long english = insertSeedDiscipline(db, admin, "Ingles Instrumental", "Leitura tecnica e vocabulario academico.");

        enrollSeed(db, maria, math);
        enrollSeed(db, maria, mobile);
        enrollSeed(db, maria, database);
        enrollSeed(db, joao, portuguese);
        enrollSeed(db, joao, history);
        enrollSeed(db, joao, english);

        insertSeedNote(db, maria, mobile, "Ciclo de vida da Activity",
                "onCreate inicia a tela, onPause indica perda parcial de foco e onDestroy finaliza a instancia.",
                true);
        insertSeedNote(db, maria, database, "Chave estrangeira",
                "Relaciona tabelas e protege a consistencia dos dados usando referencias entre registros.",
                true);
        insertSeedNote(db, joao, portuguese, "Estrutura de redacao",
                "Introducao apresenta o tema, desenvolvimento organiza argumentos e conclusao fecha a proposta.",
                true);
        insertSeedNote(db, maria, math, "Porcentagem",
                "Para calcular 15 por cento de um valor, multiplique por 0,15.",
                false);
    }

    private long insertSeedUser(SQLiteDatabase db, String name, String email, String password, String role, String code) {
        PasswordHasher.PasswordRecord record = PasswordHasher.hash(password);
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("email", email);
        values.put("password_hash", record.hash);
        values.put("password_salt", record.salt);
        values.put("role", role);
        values.put("confirmed", 1);
        values.put("confirmation_code", code);
        values.put("created_at", System.currentTimeMillis());
        return db.insert("users", null, values);
    }

    private long insertSeedDiscipline(SQLiteDatabase db, long adminId, String title, String description) {
        ContentValues values = new ContentValues();
        values.put("created_by", adminId);
        values.put("title", title);
        values.put("description", description);
        values.put("created_at", System.currentTimeMillis());
        return db.insert("disciplines", null, values);
    }

    private void enrollSeed(SQLiteDatabase db, long userId, long disciplineId) {
        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("discipline_id", disciplineId);
        values.put("created_at", System.currentTimeMillis());
        db.insert("user_disciplines", null, values);
    }

    private void insertSeedNote(SQLiteDatabase db, long userId, long disciplineId, String title, String body, boolean shared) {
        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("discipline_id", disciplineId);
        values.put("title", title);
        values.put("body", body);
        values.put("shared", shared ? 1 : 0);
        values.put("created_at", System.currentTimeMillis());
        db.insert("notes", null, values);
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.US);
    }

    private static boolean isBlank(String value) {
        return TextUtils.isEmpty(value) || value.trim().length() == 0;
    }

    private static String[] args(long first, long second) {
        return new String[]{String.valueOf(first), String.valueOf(second)};
    }

    private static String generateConfirmationCode() {
        return String.valueOf(100000 + new SecureRandom().nextInt(900000));
    }

    static final class RegisterResult {
        final boolean ok;
        final String message;
        final String confirmationCode;

        private RegisterResult(boolean ok, String message, String confirmationCode) {
            this.ok = ok;
            this.message = message;
            this.confirmationCode = confirmationCode;
        }

        static RegisterResult success(String code) {
            return new RegisterResult(true, "Cadastro criado. Confirme o e-mail para acessar.", code);
        }

        static RegisterResult error(String message) {
            return new RegisterResult(false, message, null);
        }
    }

    static final class LoginResult {
        final boolean ok;
        final String message;
        final User user;

        private LoginResult(boolean ok, String message, User user) {
            this.ok = ok;
            this.message = message;
            this.user = user;
        }

        static LoginResult success(User user) {
            return new LoginResult(true, "Login realizado.", user);
        }

        static LoginResult error(String message) {
            return new LoginResult(false, message, null);
        }
    }

    private static final class UserCredentials {
        final long id;
        final String name;
        final String email;
        final String hash;
        final String salt;
        final String role;
        final boolean confirmed;

        UserCredentials(long id, String name, String email, String hash, String salt,
                        String role, boolean confirmed) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.hash = hash;
            this.salt = salt;
            this.role = role;
            this.confirmed = confirmed;
        }
    }
}
