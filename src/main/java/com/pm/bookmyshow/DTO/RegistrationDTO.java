package com.pm.bookmyshow.DTO;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class RegistrationDTO {
     UUID user_id;
     Long event_id;

}
