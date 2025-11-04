package com.nt.cont;
//import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class Data {
 private String name;
 private String address;
 private String email;
 private String phone;
 private List<Product> products ;
}
