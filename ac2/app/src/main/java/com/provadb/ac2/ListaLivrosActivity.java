package com.provadb.ac2;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class ListaLivrosActivity extends AppCompatActivity {

    public static final String EXTRA_LIVRO_ID = "extra_livro_id";

    private static final String[] GENEROS = {
            "Romance", "Fantasia", "Terror", "Ficção científica", "Biografia"
    };

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private ListenerRegistration registration;

    private final List<Livro> todosLivros = new ArrayList<>();
    private LivroAdapter adapter;

    private EditText edtBuscaTitulo;
    private SwitchMaterial switchFavoritos;
    private Spinner spinnerFiltroGenero;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_lista_livros);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.rootLista), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        auth = FirebaseAuth.getInstance();
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();

        edtBuscaTitulo = findViewById(R.id.edtBuscaTitulo);
        switchFavoritos = findViewById(R.id.switchSomenteFavoritos);
        spinnerFiltroGenero = findViewById(R.id.spinnerFiltroGenero);

        List<String> opcoesGenero = new ArrayList<>();
        opcoesGenero.add(getString(R.string.spinner_todos_generos));
        opcoesGenero.addAll(Arrays.asList(GENEROS));
        spinnerFiltroGenero.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, opcoesGenero));

        RecyclerView recycler = findViewById(R.id.recyclerLivros);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new LivroAdapter();
        recycler.setAdapter(adapter);

        adapter.setOnLivroClickListener(livro -> {
            if (livro.getId() == null || livro.getId().isEmpty()) {
                Toast.makeText(this, R.string.msg_livro_sem_id, Toast.LENGTH_LONG).show();
                return;
            }
            Intent i = new Intent(this, CadastroLivroActivity.class);
            i.putExtra(EXTRA_LIVRO_ID, livro.getId());
            startActivity(i);
        });

        adapter.setOnLivroLongClickListener(livro -> excluirLivro(user.getUid(), livro));

        findViewById(R.id.btnNovoLivro).setOnClickListener(v ->
                startActivity(new Intent(this, CadastroLivroActivity.class)));

        edtBuscaTitulo.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                atualizarListaFiltrada();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        switchFavoritos.setOnCheckedChangeListener((buttonView, isChecked) -> atualizarListaFiltrada());
        spinnerFiltroGenero.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                atualizarListaFiltrada();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });

        carregarLivros(user.getUid());
    }

    private void excluirLivro(String uid, Livro livro) {
        if (livro.getId() == null || livro.getId().isEmpty()) {
            Toast.makeText(this, R.string.msg_livro_sem_id, Toast.LENGTH_LONG).show();
            return;
        }
        String titulo = livro.getTitulo() != null ? livro.getTitulo() : "";
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_excluir_titulo)
                .setMessage(getString(R.string.dialog_excluir_mensagem, titulo))
                .setNegativeButton(R.string.dialog_cancelar, null)
                .setPositiveButton(R.string.dialog_excluir, (d, w) ->
                        db.collection("users").document(uid).collection("livros")
                                .document(livro.getId())
                                .delete()
                                .addOnSuccessListener(aVoid ->
                                        Toast.makeText(this, R.string.msg_livro_excluido, Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(e ->
                                        Toast.makeText(this, getString(R.string.msg_erro_excluir, e.getMessage()), Toast.LENGTH_SHORT).show()))
                .show();
    }

    private void carregarLivros(String uid) {
        if (registration != null) {
            registration.remove();
        }
        registration = db.collection("users").document(uid).collection("livros")
                .addSnapshotListener((snapshot, e) -> {
                    if (e != null) {
                        Toast.makeText(this, "Erro ao carregar livros: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    todosLivros.clear();
                    if (snapshot != null) {
                        for (QueryDocumentSnapshot doc : snapshot) {
                            Livro livro = doc.toObject(Livro.class);
                            livro.setId(doc.getId());
                            todosLivros.add(livro);
                        }
                    }
                    atualizarListaFiltrada();
                });
    }

    private void atualizarListaFiltrada() {
        String trechoTitulo = edtBuscaTitulo.getText().toString().trim().toLowerCase(Locale.getDefault());
        boolean soFavoritos = switchFavoritos.isChecked();
        int posGenero = spinnerFiltroGenero.getSelectedItemPosition();
        String generoFiltro = posGenero <= 0 ? null : GENEROS[posGenero - 1];

        List<Livro> filtrados = new ArrayList<>();
        for (Livro l : todosLivros) {
            if (soFavoritos && !l.isFavorito()) {
                continue;
            }
            if (generoFiltro != null && !generoFiltro.equals(l.getGenero())) {
                continue;
            }
            if (!trechoTitulo.isEmpty()) {
                String titulo = l.getTitulo() != null ? l.getTitulo().toLowerCase(Locale.getDefault()) : "";
                if (!titulo.contains(trechoTitulo)) {
                    continue;
                }
            }
            filtrados.add(l);
        }
        adapter.definirLivros(filtrados);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (registration != null) {
            registration.remove();
            registration = null;
        }
    }
}

