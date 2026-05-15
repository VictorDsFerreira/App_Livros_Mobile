package com.provadb.ac2;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Arrays;
import java.util.List;

public class CadastroLivroActivity extends AppCompatActivity {

    private static final List<String> GENEROS_LOGICOS = Arrays.asList(
            "Romance", "Fantasia", "Terror", "Ficção científica", "Biografia"
    );

    private static final List<String> STATUS_LOGICOS = Arrays.asList(
            "Quero ler", "Lendo", "Lido"
    );

    private FirebaseFirestore db;
    private String livroIdEdicao;

    private EditText edtTitulo, edtAutor, edtAno;
    private Spinner spinnerGenero, spinnerStatus;
    private SwitchMaterial switchFavorito;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_cadastro_livro);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        livroIdEdicao = getIntent().getStringExtra(ListaLivrosActivity.EXTRA_LIVRO_ID);

        edtTitulo = findViewById(R.id.edtTitulo);
        edtAutor = findViewById(R.id.edtAutor);
        edtAno = findViewById(R.id.edtAnoPublicacao);
        spinnerGenero = findViewById(R.id.spinnerGenero);
        spinnerStatus = findViewById(R.id.spinnerStatus);
        switchFavorito = findViewById(R.id.switchFavorito);
        Button btnSalvar = findViewById(R.id.btnSalvarLivro);

        montarSpinner(spinnerGenero, GENEROS_LOGICOS);
        montarSpinner(spinnerStatus, STATUS_LOGICOS);

        if (livroIdEdicao != null) {
            btnSalvar.setText("Atualizar");
            buscarLivro(user.getUid(), livroIdEdicao);
        }

        btnSalvar.setOnClickListener(v -> salvar(user.getUid()));
    }

    private void montarSpinner(Spinner spinner, List<String> valores) {
        List<String> exibicao = new java.util.ArrayList<>();
        exibicao.add("Selecione…");
        exibicao.addAll(valores);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, exibicao);
        spinner.setAdapter(adapter);
    }

    private void buscarLivro(String uid, String livroId) {
        db.collection("users").document(uid).collection("livros").document(livroId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        Toast.makeText(this, "Livro não encontrado.", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }
                    Livro l = doc.toObject(Livro.class);
                    if (l == null) {
                        finish();
                        return;
                    }
                    l.setId(livroId);
                    edtTitulo.setText(l.getTitulo());
                    edtAutor.setText(l.getAutor());
                    edtAno.setText(String.valueOf(l.getAnoPublicacao()));
                    switchFavorito.setChecked(l.isFavorito());
                    selecionarSpinner(spinnerGenero, GENEROS_LOGICOS, l.getGenero());
                    selecionarSpinner(spinnerStatus, STATUS_LOGICOS, l.getStatusLeitura());
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Erro ao carregar: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void selecionarSpinner(Spinner spinner, List<String> valores, String valorSalvo) {
        if (valorSalvo == null) {
            return;
        }
        int idx = valores.indexOf(valorSalvo);
        if (idx >= 0) {
            spinner.setSelection(idx + 1);
        }
    }

    private void salvar(String uid) {
        String titulo = edtTitulo.getText().toString().trim();
        String autor = edtAutor.getText().toString().trim();
        String anoStr = edtAno.getText().toString().trim();

        if (titulo.isEmpty() || autor.isEmpty() || anoStr.isEmpty()) {
            Toast.makeText(this, R.string.msg_preencha_campos, Toast.LENGTH_LONG).show();
            return;
        }

        int posG = spinnerGenero.getSelectedItemPosition();
        int posS = spinnerStatus.getSelectedItemPosition();
        if (posG <= 0) {
            Toast.makeText(this, R.string.msg_selecione_genero, Toast.LENGTH_LONG).show();
            return;
        }
        if (posS <= 0) {
            Toast.makeText(this, R.string.msg_selecione_status, Toast.LENGTH_LONG).show();
            return;
        }

        String genero = GENEROS_LOGICOS.get(posG - 1);
        String status = STATUS_LOGICOS.get(posS - 1);

        int ano;
        try {
            ano = Integer.parseInt(anoStr);
        } catch (NumberFormatException ex) {
            Toast.makeText(this, R.string.msg_ano_invalido, Toast.LENGTH_LONG).show();
            return;
        }
        if (ano < 1000 || ano > 2100) {
            Toast.makeText(this, R.string.msg_ano_invalido, Toast.LENGTH_LONG).show();
            return;
        }

        Livro livro = new Livro(livroIdEdicao, titulo, autor, genero, ano, status, switchFavorito.isChecked());

        if (livroIdEdicao == null) {
            db.collection("users").document(uid).collection("livros")
                    .add(livro)
                    .addOnSuccessListener(ref -> {
                        Toast.makeText(this, "Livro cadastrado.", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Erro ao salvar: " + e.getMessage(), Toast.LENGTH_LONG).show());
        } else {
            livro.setId(livroIdEdicao);
            db.collection("users").document(uid).collection("livros").document(livroIdEdicao)
                    .set(livro)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Livro atualizado.", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Erro ao atualizar: " + e.getMessage(), Toast.LENGTH_LONG).show());
        }
    }
}
