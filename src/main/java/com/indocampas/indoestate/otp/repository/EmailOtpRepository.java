package com.indocampas.indoestate.otp.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import com.indocampas.indoestate.otp.models.EmailOtp;

public interface EmailOtpRepository extends MongoRepository<EmailOtp, String> {
}
