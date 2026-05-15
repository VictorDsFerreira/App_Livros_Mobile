package com.provadb.ac2;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class LivroAdapter extends RecyclerView.Adapter<LivroAdapter.ViewHolder> {

    public interface OnLivroClickListener {
        void onClick(Livro livro);
    }

    public interface OnLivroLongClickListener {
        void onLongClick(Livro livro);
    }

    private final List<Livro> livros = new ArrayList<>();
    private OnLivroClickListener clickListener;
    private OnLivroLongClickListener longClickListener;

    public void setOnLivroClickListener(OnLivroClickListener listener) {
        this.clickListener = listener;
    }

    public void setOnLivroLongClickListener(OnLivroLongClickListener listener) {
        this.longClickListener = listener;
    }

    public void definirLivros(List<Livro> novaLista) {
        livros.clear();
        if (novaLista != null) {
            livros.addAll(novaLista);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_livro, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Livro l = livros.get(position);
        holder.txtTitulo.setText(l.getTitulo());
        holder.txtAutor.setText(holder.itemView.getContext().getString(R.string.label_autor_valor, l.getAutor()));
        holder.txtGenero.setText(holder.itemView.getContext().getString(R.string.label_genero_valor, l.getGenero()));
        holder.txtAno.setText(holder.itemView.getContext().getString(R.string.label_ano_valor, l.getAnoPublicacao()));
        holder.txtStatus.setText(holder.itemView.getContext().getString(R.string.label_status_valor, l.getStatusLeitura()));

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onClick(l);
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) {
                longClickListener.onLongClick(l);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return livros.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtTitulo, txtAutor, txtGenero, txtAno, txtStatus;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtTitulo = itemView.findViewById(R.id.txtTitulo);
            txtAutor = itemView.findViewById(R.id.txtAutor);
            txtGenero = itemView.findViewById(R.id.txtGenero);
            txtAno = itemView.findViewById(R.id.txtAno);
            txtStatus = itemView.findViewById(R.id.txtStatus);
        }
    }
}
