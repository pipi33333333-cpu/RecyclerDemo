package com.example.recyclerdemo;
import android.view.View;
import android.view.ViewGroup;
import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.widget.ImageView;
import android.widget.TextView;
import  androidx.annotation.NonNull;

import com.bumptech.glide.Glide;

import java.util.List;
public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.MyViewHolder> {
    private List<String> nameList;

    public interface OnItemClickListener{
        void onItemClick(int position);
    }
    private OnItemClickListener mListener;
    public void setOnItemClickListener(OnItemClickListener listener){

        mListener = listener;
    }

    public ContactAdapter(List<String> nameList) {

        this.nameList = nameList;
    }

    @NonNull
    @Override
    public MyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_contact, parent, false);
        return new MyViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MyViewHolder holder, int position) {
        String realName = nameList.get(position);
        holder.tvName.setText(realName);
        String avatarUrl = "https://api.dicebear.com/7.x/adventurer/png?seed="+realName;

        Glide.with(holder.itemView.getContext())
                .load(avatarUrl)
                .into(holder.ivAvatar);

    }

    @Override
    public int getItemCount() {
        return nameList.size();
    }

    public  class MyViewHolder extends RecyclerView.ViewHolder {
        ImageView ivAvatar;
        TextView tvName;

        public MyViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.iv_avatar);
            tvName = itemView.findViewById(R.id.tv_name);
            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if(mListener!=null){
                        int position = getAdapterPosition();
                        if(position!=RecyclerView.NO_POSITION){
                            mListener.onItemClick(position);
                        }

                    }
                }
        });

    }
}
}












