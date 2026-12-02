package miniproject;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

// 회원정보 mapper

@Mapper
public interface membership_mapper {
	public String email_check(String memail);	// 이메일 중복체크
	
	public int insert_mem(membership_DTO dto);	// 회원가입
	
	public membership_DTO login_mem(membership_DTO dto);	// 로그인
	
	public String email_search(membership_DTO dto);	// 이메일 찾기
	
	public String passwd_search(membership_DTO dto);	// 비밀번호 찾기 (회원 확인)
	
	public int passwd_update(membership_DTO dto);	// 비밀번호 변경
	
	public membership_DTO select_mem_email(String memail);	// 이메일로 회원 조회 (카카오 로그인)
}