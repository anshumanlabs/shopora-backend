package com.shopora.catalog.product;

import java.util.List;

public class PageResponse<T> {

  private List<T> content;
  private int totalElements;
  private int totalPages;
  private int number;
  private int size;
  private boolean first;
  private boolean last;
  private boolean empty;

  public PageResponse() {}

  public PageResponse(
      List<T> content,
      int totalElements,
      int totalPages,
      int number,
      int size,
      boolean first,
      boolean last,
      boolean empty) {
    this.content = content;
    this.totalElements = totalElements;
    this.totalPages = totalPages;
    this.number = number;
    this.size = size;
    this.first = first;
    this.last = last;
    this.empty = empty;
  }

  public List<T> getContent() {
    return content;
  }

  public void setContent(List<T> content) {
    this.content = content;
  }

  public int getTotalElements() {
    return totalElements;
  }

  public void setTotalElements(int totalElements) {
    this.totalElements = totalElements;
  }

  public int getTotalPages() {
    return totalPages;
  }

  public void setTotalPages(int totalPages) {
    this.totalPages = totalPages;
  }

  public int getNumber() {
    return number;
  }

  public void setNumber(int number) {
    this.number = number;
  }

  public int getSize() {
    return size;
  }

  public void setSize(int size) {
    this.size = size;
  }

  public boolean isFirst() {
    return first;
  }

  public void setFirst(boolean first) {
    this.first = first;
  }

  public boolean isLast() {
    return last;
  }

  public void setLast(boolean last) {
    this.last = last;
  }

  public boolean isEmpty() {
    return empty;
  }

  public void setEmpty(boolean empty) {
    this.empty = empty;
  }
}
