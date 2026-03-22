package com.rec.rec.domain.DTO;

import lombok.Data;
import java.util.List;

@Data
public class PageResultDTO<T> {
    private List<T> list;
    private long total;
    private long pageNum;
    private long pageSize;

    public static <T> PageResultDTO<T> of(List<T> list, long total, long pageNum, long pageSize) {
        PageResultDTO<T> result = new PageResultDTO<>();
        result.setList(list);
        result.setTotal(total);
        result.setPageNum(pageNum);
        result.setPageSize(pageSize);
        return result;
    }
}
