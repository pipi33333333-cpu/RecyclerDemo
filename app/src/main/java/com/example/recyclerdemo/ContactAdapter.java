package com.example.recyclerdemo;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;

public class ContactAdapter extends ListAdapter<Contact, ContactAdapter.Holder> {
    public interface Listener { void onClick(Contact contact); }
    private final Listener listener;
    static final DiffUtil.ItemCallback<Contact> DIFF = new DiffUtil.ItemCallback<Contact>() {
        @Override public boolean areItemsTheSame(@NonNull Contact a, @NonNull Contact b) {
            return a.id.equals(b.id);
        }
        @Override public boolean areContentsTheSame(@NonNull Contact a, @NonNull Contact b) {
            return a.equals(b);
        }
    };
    public ContactAdapter(Listener listener) { super(DIFF); this.listener = listener; }
    public Contact contactAt(int position) { return getItem(position); }
    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_contact, parent, false));
    }
    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        Contact contact = getItem(position);
        holder.name.setText(contact.name);
        holder.phone.setText(contact.phone.isEmpty() ? "未填写电话 · 点击编辑" : contact.phone);
        String url = contact.avatarUrl.isEmpty()
                ? "https://api.dicebear.com/7.x/adventurer/png?seed=" + Uri.encode(contact.id) : contact.avatarUrl;
        Glide.with(holder.avatar).load(url).placeholder(R.mipmap.ic_launcher_round)
                .error(R.mipmap.ic_launcher_round).circleCrop().into(holder.avatar);
    }
    class Holder extends RecyclerView.ViewHolder {
        final TextView name, phone;
        final ImageView avatar;
        Holder(View view) {
            super(view);
            name = view.findViewById(R.id.tv_name);
            phone = view.findViewById(R.id.tv_phone);
            avatar = view.findViewById(R.id.iv_avatar);
            view.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) listener.onClick(getItem(position));
            });
        }
    }
}












